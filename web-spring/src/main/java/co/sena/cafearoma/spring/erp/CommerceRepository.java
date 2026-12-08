package co.sena.cafearoma.spring.erp;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class CommerceRepository {
    private final JdbcTemplate db;

    public CommerceRepository(JdbcTemplate db) {
        this.db = db;
    }

    BigDecimal lockActiveProduct(long id) {
        return db.query("SELECT precio_venta FROM producto WHERE id_producto = ? AND estado = TRUE FOR UPDATE",
                (row, index) -> row.getBigDecimal(1), id).stream().findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Seleccione un producto activo."));
    }

    List<ProductOption> options() {
        return db.query("""
                SELECT p.id_producto, p.codigo, p.nombre, p.precio_venta, i.stock_actual
                FROM producto p JOIN inventario i ON i.id_producto = p.id_producto
                WHERE p.estado = TRUE ORDER BY p.nombre
                """, (row, index) -> new ProductOption(row.getLong(1), row.getString(2), row.getString(3),
                        row.getBigDecimal(4), row.getBigDecimal(5)));
    }

    BigDecimal move(long productId, long userId, String origin, String reference, BigDecimal delta, String note) {
        // El cambio y la bitácora se ejecutan con la transacción abierta por el servicio.
        int updated = db.update("""
                UPDATE inventario SET stock_actual = stock_actual + ?, fecha_actualizacion = CURRENT_TIMESTAMP
                WHERE id_producto = ? AND stock_actual + ? BETWEEN 0 AND ?
                """, delta, productId, delta, ErpRules.MAX_STOCK);
        if (updated != 1) {
            throw new IllegalArgumentException(delta.signum() < 0
                    ? "Existencias insuficientes." : "La entrada supera el límite de existencias.");
        }
        BigDecimal stock = db.queryForObject("SELECT stock_actual FROM inventario WHERE id_producto = ?",
                BigDecimal.class, productId);
        db.update("""
                INSERT INTO movimiento_inventario
                (id_producto, id_usuario, origen, referencia, cantidad_delta, stock_resultante, nota)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, productId, userId, origin, reference, delta, stock, note);
        return stock;
    }

    long insertSale(Long customerId, long actor, String invoice, String payment, long productId,
                    BigDecimal quantity, BigDecimal price) {
        long id = insertHeader("id_venta", """
                INSERT INTO venta (id_cliente, id_usuario, numero_factura, medio_pago, estado)
                VALUES (?, ?, ?, ?, 'PAGADA')
                """, customerId, actor, invoice, payment);
        db.update("""
                INSERT INTO detalle_venta (id_venta, id_producto, cantidad, precio_unitario) VALUES (?, ?, ?, ?)
                """, id, productId, quantity, price);
        return id;
    }

    long insertPurchase(long supplierId, long actor, String invoice, long productId, BigDecimal quantity,
                        BigDecimal cost) {
        long id = insertHeader("id_compra", """
                INSERT INTO compra (id_proveedor, id_usuario, numero_factura_proveedor, estado)
                VALUES (?, ?, ?, 'RECIBIDA')
                """, supplierId, actor, invoice);
        db.update("""
                INSERT INTO detalle_compra (id_compra, id_producto, cantidad, costo_unitario) VALUES (?, ?, ?, ?)
                """, id, productId, quantity, cost);
        return id;
    }

    private long insertHeader(String keyColumn, String sql, Object... values) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        db.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql, new String[]{keyColumn});
            for (int index = 0; index < values.length; index++) {
                statement.setObject(index + 1, values[index]);
            }
            return statement;
        }, keys);
        Number id = keys.getKey();
        if (id == null) {
            throw new IllegalStateException("La operación no generó un identificador.");
        }
        return id.longValue();
    }

    List<TradeRow> sales() {
        return trades("""
                SELECT v.id_venta, v.numero_factura, v.fecha, COALESCE(c.nombre_completo, 'Consumidor final'),
                       p.nombre, d.cantidad, d.precio_unitario, v.estado
                FROM venta v JOIN detalle_venta d ON d.id_venta = v.id_venta
                JOIN producto p ON p.id_producto = d.id_producto LEFT JOIN cliente c ON c.id_cliente = v.id_cliente
                ORDER BY v.id_venta DESC, p.id_producto LIMIT 250
                """);
    }

    List<TradeRow> purchases() {
        return trades("""
                SELECT c.id_compra, c.numero_factura_proveedor, c.fecha, pr.razon_social, p.nombre,
                       d.cantidad, d.costo_unitario, c.estado
                FROM compra c JOIN detalle_compra d ON d.id_compra = c.id_compra
                JOIN proveedor pr ON pr.id_proveedor = c.id_proveedor
                JOIN producto p ON p.id_producto = d.id_producto
                ORDER BY c.id_compra DESC, p.id_producto LIMIT 250
                """);
    }

    private List<TradeRow> trades(String sql) {
        return db.query(sql, (row, i) -> {
            BigDecimal quantity = row.getBigDecimal(6);
            BigDecimal unitValue = row.getBigDecimal(7);
            return new TradeRow(row.getLong(1), row.getString(2),
                    row.getTimestamp(3).toLocalDateTime(), row.getString(4), row.getString(5),
                    quantity, quantity.multiply(unitValue), row.getString(8));
        });
    }

    List<MovementRow> movements() {
        return db.query("""
                SELECT m.id_movimiento, m.fecha, p.codigo, p.nombre, m.origen, m.referencia,
                       m.cantidad_delta, m.stock_resultante, m.nota
                FROM movimiento_inventario m JOIN producto p ON p.id_producto = m.id_producto
                ORDER BY m.id_movimiento DESC LIMIT 250
                """, (row, i) -> new MovementRow(row.getLong(1), row.getTimestamp(2).toLocalDateTime(),
                        row.getString(3), row.getString(4), row.getString(5), row.getString(6),
                        row.getBigDecimal(7), row.getBigDecimal(8), row.getString(9)));
    }

    BigDecimal purchaseTotal(LocalDate from, LocalDate to) {
        return db.queryForObject("""
                SELECT COALESCE(SUM(d.cantidad * d.costo_unitario), 0)
                FROM compra c JOIN detalle_compra d ON d.id_compra = c.id_compra
                WHERE c.estado = 'RECIBIDA' AND c.fecha >= ? AND c.fecha < ?
                """, BigDecimal.class, from.atStartOfDay(), to.plusDays(1).atStartOfDay());
    }

    List<ProductTotal> salesByProduct(LocalDate from, LocalDate to) {
        return db.query("""
                SELECT p.codigo, p.nombre, SUM(d.cantidad), SUM(d.cantidad * d.precio_unitario) AS total
                FROM venta v JOIN detalle_venta d ON d.id_venta = v.id_venta
                JOIN producto p ON p.id_producto = d.id_producto
                WHERE v.estado = 'PAGADA' AND v.fecha >= ? AND v.fecha < ?
                GROUP BY p.id_producto, p.codigo, p.nombre ORDER BY total DESC, p.codigo
                """, (row, i) -> new ProductTotal(row.getString(1), row.getString(2), row.getBigDecimal(3),
                row.getBigDecimal(4)), from.atStartOfDay(), to.plusDays(1).atStartOfDay());
    }

    List<DailyTotal> salesByDay(LocalDate from, LocalDate to) {
        return db.query("""
                SELECT CAST(v.fecha AS DATE) AS dia, SUM(d.cantidad * d.precio_unitario)
                FROM venta v JOIN detalle_venta d ON d.id_venta = v.id_venta
                WHERE v.estado = 'PAGADA' AND v.fecha >= ? AND v.fecha < ?
                GROUP BY CAST(v.fecha AS DATE) ORDER BY dia
                """, (row, i) -> new DailyTotal(row.getDate(1).toLocalDate(), row.getBigDecimal(2)),
                from.atStartOfDay(), to.plusDays(1).atStartOfDay());
    }

    public record ProductOption(long id, String code, String name, BigDecimal price, BigDecimal stock) {}
    public record MovementRow(long id, LocalDateTime date, String code, String product, String origin,
                              String reference, BigDecimal quantity, BigDecimal stock, String note) {}
    public record TradeRow(long id, String invoice, LocalDateTime date, String partner, String product,
                           BigDecimal quantity, BigDecimal total, String status) {}
    public record ProductTotal(String code, String product, BigDecimal quantity, BigDecimal total) {}
    public record DailyTotal(LocalDate date, BigDecimal total) {}
}
