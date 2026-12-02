package co.sena.cafearoma.spring;
import co.sena.cafearoma.model.*;
/** Formulario separado del modelo persistido; nunca enlaza existencias. */
public class ProductForm {
    private String categoryId = "", code = "", name = "", description = "", unit = "unidad", price = "", minimumStock = "0";
    private boolean active = true;
    public ProductInput input() { return new ProductInput(categoryId, code, name, description, unit, price, minimumStock, active); }
    public static ProductForm from(Product p) {
        ProductForm f = new ProductForm(); f.categoryId=Long.toString(p.categoryId()); f.code=p.code(); f.name=p.name();
        f.description=p.description(); f.unit=p.unit(); f.price=p.price().toPlainString(); f.minimumStock=p.minimumStock().toPlainString(); f.active=p.active(); return f;
    }
    public String getCategoryId() { return categoryId; } public void setCategoryId(String v) { categoryId=v; }
    public String getCode() { return code; } public void setCode(String v) { code=v; }
    public String getName() { return name; } public void setName(String v) { name=v; }
    public String getDescription() { return description; } public void setDescription(String v) { description=v; }
    public String getUnit() { return unit; } public void setUnit(String v) { unit=v; }
    public String getPrice() { return price; } public void setPrice(String v) { price=v; }
    public String getMinimumStock() { return minimumStock; } public void setMinimumStock(String v) { minimumStock=v; }
    public boolean isActive() { return active; } public void setActive(boolean v) { active=v; }
}
