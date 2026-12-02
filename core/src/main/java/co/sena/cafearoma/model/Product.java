package co.sena.cafearoma.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Catálogo comercial; las existencias se consultan desde inventario. */
public record Product(long id, long categoryId, String code, String name,
        String description, String unit, BigDecimal price, BigDecimal minimumStock,
        boolean active, BigDecimal currentStock, String categoryName,
        LocalDateTime updatedAt) {
    public long getId() { return id; }
    public long getCategoryId() { return categoryId; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getUnit() { return unit; }
    public BigDecimal getPrice() { return price; }
    public BigDecimal getMinimumStock() { return minimumStock; }
    public boolean isActive() { return active; }
    public BigDecimal getCurrentStock() { return currentStock; }
    public String getCategoryName() { return categoryName; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
