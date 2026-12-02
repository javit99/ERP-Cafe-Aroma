package co.sena.cafearoma.service;
import java.util.List;
public class ValidationException extends RuntimeException {
    private final List<String> errors;
    public ValidationException(String message) { this(List.of(message)); }
    public ValidationException(List<String> errors) {
        super(String.join(" ", errors)); this.errors = List.copyOf(errors);
    }
    public List<String> getErrors() { return errors; }
}
