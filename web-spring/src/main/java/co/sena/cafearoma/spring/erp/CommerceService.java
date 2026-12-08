package co.sena.cafearoma.spring.erp;

import java.math.BigDecimal;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CommerceService {
    private static final Set<String> PAYMENTS = Set.of("EFECTIVO", "TARJETA", "TRANSFERENCIA");
    private final CommerceRepository records;
    private final PartnerDirectory partners;
    private final AccountDirectory accounts;

    public CommerceService(CommerceRepository records, PartnerDirectory partners, AccountDirectory accounts) {
        this.records = records;
        this.partners = partners;
        this.accounts = accounts;
    }

    @Transactional
    public Receipt sale(Sale input, String email) {
        String invoice = ErpRules.identifier(input.invoice(), "la factura de venta", 30);
        BigDecimal quantity = ErpRules.positive(input.quantity());
        if (input.payment() == null || !PAYMENTS.contains(input.payment())) {
            throw new IllegalArgumentException("Seleccione un medio de pago.");
        }
        long actor = accounts.activeId(email);
        if (input.customerId() != null) {
            partners.requireActive(PartnerDirectory.Kind.CUSTOMER, input.customerId());
        }
        BigDecimal price = records.lockActiveProduct(input.productId());
        long id = records.insertSale(input.customerId(), actor, invoice, input.payment(), input.productId(),
                quantity, price);
        BigDecimal stock = records.move(input.productId(), actor, "VENTA", invoice, quantity.negate(), null);
        return new Receipt(id, invoice, quantity.multiply(price), stock);
    }

    @Transactional
    public Receipt purchase(Purchase input, String email) {
        String invoice = ErpRules.identifier(input.invoice(), "la factura del proveedor", 40);
        BigDecimal quantity = ErpRules.positive(input.quantity());
        BigDecimal cost = ErpRules.decimal(input.cost(), "el costo unitario");
        if (cost.signum() < 0) {
            throw new IllegalArgumentException("El costo unitario no puede ser negativo.");
        }
        long actor = accounts.activeId(email);
        partners.requireActive(PartnerDirectory.Kind.SUPPLIER, input.supplierId());
        records.lockActiveProduct(input.productId());
        long id = records.insertPurchase(input.supplierId(), actor, invoice, input.productId(), quantity, cost);
        BigDecimal stock = records.move(input.productId(), actor, "COMPRA", invoice, quantity, null);
        return new Receipt(id, invoice, quantity.multiply(cost), stock);
    }

    @Transactional
    public AdjustmentResult adjust(Adjustment input, String email) {
        BigDecimal delta = ErpRules.decimal(input.quantity(), "la cantidad del ajuste");
        if (delta.signum() == 0) {
            throw new IllegalArgumentException("El ajuste debe ser distinto de cero.");
        }
        String note = ErpRules.text(input.note(), "el motivo del ajuste", 180, true);
        long actor = accounts.activeId(email);
        records.lockActiveProduct(input.productId());
        return new AdjustmentResult(records.move(input.productId(), actor, "AJUSTE", "MANUAL", delta, note));
    }

    public record Sale(String invoice, Long customerId, long productId, BigDecimal quantity, String payment) {}
    public record Purchase(String invoice, long supplierId, long productId, BigDecimal quantity, BigDecimal cost) {}
    public record Adjustment(long productId, BigDecimal quantity, String note) {}
    public record Receipt(long id, String invoice, BigDecimal total, BigDecimal stock) {}
    public record AdjustmentResult(BigDecimal stock) {}
}
