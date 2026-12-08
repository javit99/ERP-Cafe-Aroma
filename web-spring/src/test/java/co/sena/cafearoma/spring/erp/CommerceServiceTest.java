package co.sena.cafearoma.spring.erp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mockito;

class CommerceServiceTest {
    private static final String USER = "operador@example.com";
    private final CommerceRepository records = mock(CommerceRepository.class);
    private final PartnerDirectory partners = mock(PartnerDirectory.class);
    private final AccountDirectory accounts = mock(AccountDirectory.class);
    private final CommerceService commerce = new CommerceService(records, partners, accounts);

    @Test
    void saleUsesCatalogPriceAndRecordsStockOutput() {
        BigDecimal amount = new BigDecimal("2.00");
        BigDecimal price = new BigDecimal("12.50");
        when(accounts.activeId(USER)).thenReturn(1L);
        when(records.lockActiveProduct(7L)).thenReturn(price);
        when(records.insertSale(3L, 1L, "V-25", "EFECTIVO", 7L, amount, price)).thenReturn(5L);
        when(records.move(7L, 1L, "VENTA", "V-25", amount.negate(), null)).thenReturn(BigDecimal.ONE);

        var result = commerce.sale(new CommerceService.Sale("v-25", 3L, 7L, amount, "EFECTIVO"), USER);

        assertEquals(new BigDecimal("25.0000"), result.total());
        assertEquals(BigDecimal.ONE, result.stock());
        InOrder order = Mockito.inOrder(partners, records);
        order.verify(partners).requireActive(PartnerDirectory.Kind.CUSTOMER, 3L);
        order.verify(records).lockActiveProduct(7L);
        order.verify(records).insertSale(3L, 1L, "V-25", "EFECTIVO", 7L, amount, price);
        order.verify(records).move(7L, 1L, "VENTA", "V-25", amount.negate(), null);
    }

    @Test
    void purchaseRejectsNegativeCostBeforeWriting() {
        assertThrows(IllegalArgumentException.class, () -> commerce.purchase(
                new CommerceService.Purchase("C-5", 2L, 7L, BigDecimal.ONE, BigDecimal.valueOf(-3)), USER));
        verifyNoInteractions(records, partners, accounts);
    }

    @Test
    void adjustmentRequiresNonzeroQuantityAndReason() {
        assertThrows(IllegalArgumentException.class, () -> commerce.adjust(
                new CommerceService.Adjustment(7L, BigDecimal.ZERO, "Conteo"), USER));
        assertThrows(IllegalArgumentException.class, () -> commerce.adjust(
                new CommerceService.Adjustment(7L, BigDecimal.ONE, " "), USER));
        verifyNoInteractions(records, partners, accounts);
    }
}
