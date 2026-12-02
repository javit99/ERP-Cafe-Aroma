package co.sena.cafearoma.service;

import co.sena.cafearoma.dao.ProductDao;
import co.sena.cafearoma.model.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

public final class ProductService {
    public static final List<String> UNITS = List.of("unidad", "gramo", "kilogramo", "litro", "mililitro", "paquete");
    private final ProductDao dao;
    public ProductService(ProductDao dao) { this.dao = dao; }
    public List<Category> categories() { try { return dao.categories(); } catch (SQLException e) { throw translate(e); } }
    public Product get(long id) { try { return dao.find(id).orElseThrow(() -> new ValidationException("El producto no existe.")); } catch (SQLException e) { throw translate(e); } }
    public List<Product> list(String query, String from, String to) {
        String q = query == null ? "" : query.strip();
        if (q.length() > 100) { throw new ValidationException("La búsqueda admite máximo 100 caracteres."); }
        LocalDate start = date(from), end = date(to);
        if (start != null && end != null && start.isAfter(end)) { throw new ValidationException("La fecha inicial no puede superar la final."); }
        try { return dao.list(q, start, end); } catch (SQLException e) { throw translate(e); }
    }
    public long create(ProductInput input) {
        Product product = validate(0, input);
        try { return dao.insert(product); } catch (SQLException e) { throw translate(e); }
    }
    public void update(long id, ProductInput input) {
        if (id <= 0) { throw new ValidationException("Identificador inválido."); }
        Product product = validate(id, input);
        try { dao.update(product); } catch (SQLException e) { throw translate(e); }
    }
    public void delete(long id) {
        if (id <= 0) { throw new ValidationException("Identificador inválido."); }
        try { dao.delete(id); } catch (SQLException e) { throw translate(e); }
    }
    public static Product validate(long id, ProductInput i) {
        List<String> errors = new ArrayList<>();
        String code = clean(i.code()), name = clean(i.name()), description = clean(i.description()), unit = clean(i.unit());
        if (!code.matches("[A-Za-z0-9-]{1,30}")) { errors.add("El código requiere de 1 a 30 letras, números o guiones."); }
        if (name.isBlank() || name.length() > 100) { errors.add("El nombre requiere de 1 a 100 caracteres."); }
        if (name.codePoints().anyMatch(Character::isISOControl)) { errors.add("El nombre no admite caracteres de control."); }
        if (description.length() > 255) { errors.add("La descripción admite máximo 255 caracteres."); }
        if (!UNITS.contains(unit)) { errors.add("Seleccione una unidad válida."); }
        long category = 0;
        try { category = Long.parseLong(clean(i.categoryId())); if (category <= 0) { throw new NumberFormatException(); } }
        catch (NumberFormatException ex) { errors.add("Seleccione una categoría válida."); }
        BigDecimal price = decimal(i.price(), "El precio", errors), minimum = decimal(i.minimumStock(), "El mínimo", errors);
        if (!errors.isEmpty()) { throw new ValidationException(errors); }
        return new Product(id, category, code.toUpperCase(Locale.ROOT), name, description, unit,
                price, minimum, i.active(), BigDecimal.ZERO, "", null);
    }
    private static BigDecimal decimal(String raw, String label, List<String> errors) {
        if (!clean(raw).matches("[0-9]{1,10}(\\.[0-9]{1,2})?")) {
            errors.add(label + " debe estar entre 0 y 9999999999.99, con máximo dos decimales y punto decimal.");
            return BigDecimal.ZERO;
        }
        return new BigDecimal(clean(raw));
    }
    private LocalDate date(String raw) {
        if (raw == null || raw.isBlank()) { return null; }
        try {
            if (!raw.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) { throw new DateTimeParseException("formato", raw, 0); }
            LocalDate d = LocalDate.parse(raw);
            if (d.getYear() < 1900 || d.getYear() > 9998) { throw new DateTimeParseException("rango", raw, 0); }
            return d;
        } catch (DateTimeParseException ex) { throw new ValidationException("Use fechas válidas entre 1900 y 9998 en formato año-mes-día."); }
    }
    private static String clean(String s) { return s == null ? "" : s.strip(); }
    private RuntimeException translate(SQLException ex) {
        if (ex.getSQLState() != null && ex.getSQLState().startsWith("23")) {
            return new ValidationException("El código ya existe o el producto tiene movimientos relacionados. Revise los datos.");
        }
        System.err.println("Error JDBC " + ex.getSQLState() + ": " + ex.getErrorCode());
        return new IllegalStateException("No fue posible completar la operación en la base de datos.", ex);
    }
}
