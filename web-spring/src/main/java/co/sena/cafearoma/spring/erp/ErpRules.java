package co.sena.cafearoma.spring.erp;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.regex.Pattern;

final class ErpRules {
    static final BigDecimal MAX_STOCK = new BigDecimal("9999999999.99");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s.]+(?:\\.[^@\\s.]+)+$");
    private static final Pattern IDENTIFIER = Pattern.compile("[A-Z0-9][A-Z0-9-]*");

    private ErpRules() {}

    static String text(String value, String label, int max, boolean required) {
        String clean = value == null ? "" : value.strip();
        if (clean.length() > max || (required && clean.isEmpty()) || clean.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Revise " + label + ". El máximo es de " + max + " caracteres.");
        }
        return clean.isEmpty() ? null : clean;
    }

    static String identifier(String value, String label, int max) {
        String clean = text(value, label, max, true).toUpperCase(Locale.ROOT);
        if (!IDENTIFIER.matcher(clean).matches()) {
            throw new IllegalArgumentException("Use letras, números y guiones en " + label + ".");
        }
        return clean;
    }

    static String email(String value, boolean required) {
        String email = text(value, "el correo electrónico", 120, required);
        if (email != null && !EMAIL.matcher(email).matches()) {
            throw new IllegalArgumentException("Ingrese un correo electrónico válido.");
        }
        return email == null ? null : email.toLowerCase(Locale.ROOT);
    }

    static BigDecimal decimal(BigDecimal value, String label) {
        if (value == null || value.abs().compareTo(MAX_STOCK) > 0 || value.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Revise " + label + ". Use hasta dos decimales.");
        }
        return value.setScale(2);
    }

    static BigDecimal positive(BigDecimal value) {
        BigDecimal quantity = decimal(value, "la cantidad");
        if (quantity.signum() <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
        }
        return quantity;
    }

    static void password(String value) {
        if (value == null || value.isBlank() || value.length() < 8
                || value.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("La contraseña requiere al menos 8 caracteres y hasta 72 bytes.");
        }
    }

    static void range(LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to) || ChronoUnit.DAYS.between(from, to) > 366
                || from.getYear() < 1900 || to.getYear() > 9998) {
            throw new IllegalArgumentException("Indique un período válido de hasta 366 días de diferencia.");
        }
    }
}
