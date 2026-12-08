package co.sena.cafearoma.spring.erp;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class PartnerDirectory {
    private final JdbcTemplate db;

    public PartnerDirectory(JdbcTemplate db) {
        this.db = db;
    }

    public List<Partner> list(Kind kind) {
        return db.query("""
                SELECT %s, tipo_documento, numero_documento, %s, %s, telefono, correo, direccion, estado
                FROM %s ORDER BY %s
                """.formatted(kind.key, kind.name, kind == Kind.SUPPLIER ? "nombre_contacto" : "NULL",
                        kind.table, kind.name),
                (row, index) -> new Partner(row.getLong(1), row.getString(2), row.getString(3), row.getString(4),
                        row.getString(5), row.getString(6), row.getString(7), row.getString(8), row.getBoolean(9)));
    }

    public List<Option> activeOptions(Kind kind) {
        return db.query("SELECT " + kind.key + ", " + kind.name + " FROM " + kind.table
                        + " WHERE estado = TRUE ORDER BY " + kind.name,
                (row, index) -> new Option(row.getLong(1), row.getString(2)));
    }

    void requireActive(Kind kind, long id) {
        // El tercero queda protegido durante el registro de la compra o de la venta.
        boolean exists = !db.queryForList("SELECT " + kind.key + " FROM " + kind.table
                + " WHERE " + kind.key + " = ? AND estado = TRUE FOR UPDATE", Long.class, id).isEmpty();
        if (!exists) {
            throw new IllegalArgumentException("Seleccione un tercero activo.");
        }
    }

    public void save(Kind kind, Long id, PartnerInput value) {
        String documentType = ErpRules.identifier(value.documentType(), "el tipo de documento", 20);
        if (!List.of("CC", "CE", "NIT", "PASAPORTE").contains(documentType)) {
            throw new IllegalArgumentException("Seleccione un tipo de documento válido.");
        }
        String document = ErpRules.identifier(value.document(), "el documento", 25);
        String displayName = ErpRules.text(value.name(), "el nombre", kind == Kind.SUPPLIER ? 140 : 120, true);
        String contact = kind == Kind.SUPPLIER ? ErpRules.text(value.contact(), "el contacto", 120, false) : null;
        String phone = ErpRules.text(value.phone(), "el teléfono", 25, false);
        String email = ErpRules.email(value.email(), false);
        String address = ErpRules.text(value.address(), "la dirección", 180, false);
        boolean active = value.active() != null ? value.active() : id == null;
        if (id != null && value.active() == null) {
            throw new IllegalArgumentException("Indique si el contacto está activo.");
        }
        if (id == null) {
            if (kind == Kind.SUPPLIER) {
                db.update("""
                        INSERT INTO proveedor (tipo_documento, numero_documento, razon_social, nombre_contacto,
                                               telefono, correo, direccion, estado) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                        """, documentType, document, displayName, contact, phone, email, address, active);
            } else {
                db.update("""
                        INSERT INTO cliente (tipo_documento, numero_documento, nombre_completo, telefono,
                                             correo, direccion, estado) VALUES (?, ?, ?, ?, ?, ?, ?)
                        """, documentType, document, displayName, phone, email, address, active);
            }
            return;
        }
        int updated = kind == Kind.SUPPLIER
                ? db.update("""
                        UPDATE proveedor SET tipo_documento = ?, numero_documento = ?, razon_social = ?,
                        nombre_contacto = ?, telefono = ?, correo = ?, direccion = ?, estado = ? WHERE id_proveedor = ?
                        """, documentType, document, displayName, contact, phone, email, address, active, id)
                : db.update("""
                        UPDATE cliente SET tipo_documento = ?, numero_documento = ?, nombre_completo = ?,
                        telefono = ?, correo = ?, direccion = ?, estado = ? WHERE id_cliente = ?
                        """, documentType, document, displayName, phone, email, address, active, id);
        if (updated != 1) {
            throw new IllegalArgumentException("El contacto no existe.");
        }
    }

    public enum Kind {
        CUSTOMER("cliente", "id_cliente", "nombre_completo"),
        SUPPLIER("proveedor", "id_proveedor", "razon_social");

        private final String table;
        private final String key;
        private final String name;

        Kind(String table, String key, String name) {
            this.table = table;
            this.key = key;
            this.name = name;
        }
    }

    public record PartnerInput(String documentType, String document, String name, String contact, String phone,
                               String email, String address, Boolean active) {}
    public record Partner(long id, String documentType, String document, String name, String contact, String phone,
                          String email, String address, boolean active) {}
    public record Option(long id, String name) {}
}
