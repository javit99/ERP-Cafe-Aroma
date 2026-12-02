package co.sena.cafearoma.model;
public record Category(long id, String name) {
    public long getId() { return id; }
    public String getName() { return name; }
}
