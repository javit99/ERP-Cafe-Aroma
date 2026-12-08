package co.sena.cafearoma.dao;

import co.sena.cafearoma.config.Database;
import co.sena.cafearoma.model.Category;
import co.sena.cafearoma.model.Product;
import co.sena.cafearoma.service.ValidationException;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/** JDBC con parámetros y transacciones para conservar producto e inventario. */
public final class ProductDao {
    private final Database database;
    private static final String SELECT = "SELECT p.*, c.nombre AS categoria_nombre, "
            + "i.stock_actual, i.fecha_actualizacion FROM producto p "
            + "JOIN categoria c ON c.id_categoria=p.id_categoria "
            + "JOIN inventario i ON i.id_producto=p.id_producto ";
    public ProductDao(Database database) { this.database = database; }
    public List<Category> categories() throws SQLException {
        try (Connection c = database.connect(); PreparedStatement s = c.prepareStatement(
                "SELECT id_categoria,nombre FROM categoria WHERE estado=TRUE ORDER BY nombre"); ResultSet r = s.executeQuery()) {
            List<Category> rows = new ArrayList<>();
            while (r.next()) { rows.add(new Category(r.getLong(1), r.getString(2))); }
            return rows;
        }
    }
    public List<Product> list(String query, LocalDate from, LocalDate to) throws SQLException {
        String sql = SELECT + "WHERE (LOWER(p.codigo) LIKE ? ESCAPE '!' OR LOWER(p.nombre) LIKE ? ESCAPE '!') "
                + (from != null ? "AND i.fecha_actualizacion >= ? " : "")
                + (to != null ? "AND i.fecha_actualizacion < ? " : "") + "ORDER BY p.id_producto";
        try (Connection c = database.connect(); PreparedStatement s = c.prepareStatement(sql)) {
            String literal = query.toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_");
            s.setString(1, "%" + literal + "%"); s.setString(2, "%" + literal + "%"); int index = 3;
            if (from != null) { s.setTimestamp(index++, Timestamp.valueOf(from.atStartOfDay())); }
            if (to != null) { s.setTimestamp(index, Timestamp.valueOf(to.plusDays(1).atStartOfDay())); }
            List<Product> rows = new ArrayList<>();
            try (ResultSet r = s.executeQuery()) { while (r.next()) { rows.add(map(r)); } }
            return rows;
        }
    }
    public Optional<Product> find(long id) throws SQLException {
        try (Connection c = database.connect(); PreparedStatement s = c.prepareStatement(SELECT + "WHERE p.id_producto=?")) {
            s.setLong(1, id);
            try (ResultSet r = s.executeQuery()) { return r.next() ? Optional.of(map(r)) : Optional.empty(); }
        }
    }
    public long insert(Product p) throws SQLException {
        try (Connection c = database.connect()) {
            c.setAutoCommit(false);
            try {
                requireCategory(c, p.categoryId());
                long id;
                try (PreparedStatement s = c.prepareStatement("INSERT INTO producto "
                        + "(id_categoria,codigo,nombre,descripcion,unidad_medida,precio_venta,stock_minimo,estado) VALUES (?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                    bind(s, p); s.executeUpdate();
                    try (ResultSet keys = s.getGeneratedKeys()) {
                        if (!keys.next()) { throw new SQLException("No se obtuvo el identificador."); }
                        id = keys.getLong(1);
                    }
                }
                try (PreparedStatement s = c.prepareStatement("INSERT INTO inventario (id_producto,stock_actual) VALUES (?,0)")) {
                    s.setLong(1, id); s.executeUpdate();
                }
                c.commit(); return id;
            } catch (SQLException | RuntimeException ex) { c.rollback(); throw ex; }
        }
    }
    public void update(Product p) throws SQLException {
        try (Connection c = database.connect()) {
            c.setAutoCommit(false);
            try {
                requireCategory(c, p.categoryId());
                try (PreparedStatement s = c.prepareStatement("UPDATE producto SET id_categoria=?,codigo=?,nombre=?,descripcion=?,unidad_medida=?,precio_venta=?,stock_minimo=?,estado=? WHERE id_producto=?")) {
                    bind(s, p); s.setLong(9, p.id());
                    if (s.executeUpdate() != 1) { throw new ValidationException("El producto no existe."); }
                }
                try (PreparedStatement s = c.prepareStatement("UPDATE inventario SET fecha_actualizacion=CURRENT_TIMESTAMP WHERE id_producto=?")) {
                    s.setLong(1, p.id()); s.executeUpdate();
                }
                c.commit();
            } catch (SQLException | RuntimeException ex) { c.rollback(); throw ex; }
        }
    }
    public void delete(long id) throws SQLException {
        try (Connection c = database.connect()) {
            c.setAutoCommit(false);
            try {
                // Compras, ventas y eliminación adquieren primero el bloqueo de producto.
                try (PreparedStatement s = c.prepareStatement("SELECT id_producto FROM producto WHERE id_producto=? FOR UPDATE")) {
                    s.setLong(1, id);
                    try (ResultSet r = s.executeQuery()) {
                        if (!r.next()) { throw new ValidationException("El producto no existe."); }
                    }
                }
                try (PreparedStatement s = c.prepareStatement("SELECT stock_actual FROM inventario WHERE id_producto=? FOR UPDATE")) {
                    s.setLong(1, id);
                    try (ResultSet r = s.executeQuery()) {
                        if (!r.next()) { throw new ValidationException("El producto no existe."); }
                        if (r.getBigDecimal(1).signum() != 0) { throw new ValidationException("No se puede eliminar un producto con existencias."); }
                    }
                }
                try (PreparedStatement s = c.prepareStatement("DELETE FROM inventario WHERE id_producto=?")) { s.setLong(1, id); s.executeUpdate(); }
                // Las llaves foráneas impiden borrar productos con movimientos históricos.
                try (PreparedStatement s = c.prepareStatement("DELETE FROM producto WHERE id_producto=?")) { s.setLong(1, id); s.executeUpdate(); }
                c.commit();
            } catch (SQLException | RuntimeException ex) { c.rollback(); throw ex; }
        }
    }
    private void requireCategory(Connection c, long id) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("SELECT id_categoria FROM categoria WHERE id_categoria=? AND estado=TRUE")) {
            s.setLong(1, id);
            try (ResultSet r = s.executeQuery()) { if (!r.next()) { throw new ValidationException("Seleccione una categoría activa."); } }
        }
    }
    private void bind(PreparedStatement s, Product p) throws SQLException {
        s.setLong(1, p.categoryId()); s.setString(2, p.code()); s.setString(3, p.name());
        s.setString(4, p.description()); s.setString(5, p.unit()); s.setBigDecimal(6, p.price());
        s.setBigDecimal(7, p.minimumStock()); s.setBoolean(8, p.active());
    }
    private Product map(ResultSet r) throws SQLException {
        return new Product(r.getLong("id_producto"), r.getLong("id_categoria"), r.getString("codigo"),
                r.getString("nombre"), r.getString("descripcion"), r.getString("unidad_medida"),
                r.getBigDecimal("precio_venta"), r.getBigDecimal("stock_minimo"), r.getBoolean("estado"),
                r.getBigDecimal("stock_actual"), r.getString("categoria_nombre"), r.getTimestamp("fecha_actualizacion").toLocalDateTime());
    }
}
