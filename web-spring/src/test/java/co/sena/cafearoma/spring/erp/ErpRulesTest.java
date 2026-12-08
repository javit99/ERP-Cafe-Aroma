package co.sena.cafearoma.spring.erp;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ErpRulesTest {
    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "1.001", "10000000000"})
    void quantityRejectsInvalidAmounts(String value) {
        assertThrows(IllegalArgumentException.class, () -> ErpRules.positive(new BigDecimal(value)));
    }

    @Test
    void moneyKeepsTwoDecimalPlaces() {
        assertEquals(new BigDecimal("2.50"), ErpRules.positive(new BigDecimal("2.500")));
    }

    @Test
    void invoiceUsesCanonicalUppercase() {
        assertEquals("V-23", ErpRules.identifier(" v-23 ", "la factura", 30));
        assertThrows(IllegalArgumentException.class, () -> ErpRules.identifier("V/23", "la factura", 30));
    }

    @Test
    void optionalAndRequiredEmailFollowSameValidation() {
        assertEquals("ventas@example.com", ErpRules.email(" Ventas@Example.COM ", true));
        assertEquals(null, ErpRules.email("", false));
        assertThrows(IllegalArgumentException.class, () -> ErpRules.email("usuario sin dominio", true));
    }

    @Test
    void passwordLimitCountsUtf8Bytes() {
        assertDoesNotThrow(() -> ErpRules.password("á".repeat(36)));
        assertThrows(IllegalArgumentException.class, () -> ErpRules.password("á".repeat(37)));
        assertThrows(IllegalArgumentException.class, () -> ErpRules.password("cafe"));
    }

    @Test
    void reportChecksDateOrderAndLength() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        assertDoesNotThrow(() -> ErpRules.range(from, from));
        assertThrows(IllegalArgumentException.class, () -> ErpRules.range(from.plusDays(1), from));
        assertThrows(IllegalArgumentException.class, () -> ErpRules.range(from, from.plusDays(367)));
    }
}
