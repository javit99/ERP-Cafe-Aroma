package co.sena.cafearoma.model;
public record ProductInput(String categoryId, String code, String name,
        String description, String unit, String price, String minimumStock, boolean active) { }
