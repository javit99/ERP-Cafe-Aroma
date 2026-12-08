package co.sena.cafearoma.spring.erp;

import co.sena.cafearoma.model.Product;
import co.sena.cafearoma.service.ProductService;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ErpApi {
    private final CommerceRepository records;
    private final CommerceService commerce;
    private final PartnerDirectory directory;
    private final AccountDirectory accounts;
    private final ProductService products;

    public ErpApi(CommerceRepository records, CommerceService commerce, PartnerDirectory directory,
                  AccountDirectory accounts, ProductService products) {
        this.records = records;
        this.commerce = commerce;
        this.directory = directory;
        this.accounts = accounts;
        this.products = products;
    }

    @GetMapping("/ventas")
    List<CommerceRepository.TradeRow> sales() {
        return records.sales();
    }

    @GetMapping("/compras")
    List<CommerceRepository.TradeRow> purchases() {
        return records.purchases();
    }

    @GetMapping("/ventas/opciones")
    TradeOptions saleOptions() {
        return new TradeOptions(records.options(), directory.activeOptions(PartnerDirectory.Kind.CUSTOMER));
    }

    @GetMapping("/compras/opciones")
    TradeOptions purchaseOptions() {
        return new TradeOptions(records.options(), directory.activeOptions(PartnerDirectory.Kind.SUPPLIER));
    }

    @GetMapping("/inventario/movimientos")
    List<CommerceRepository.MovementRow> movements() {
        return records.movements();
    }

    @PostMapping("/ventas")
    @ResponseStatus(HttpStatus.CREATED)
    CommerceService.Receipt sale(@RequestBody CommerceService.Sale sale, Principal principal) {
        return commerce.sale(sale, principal.getName());
    }

    @PostMapping("/compras")
    @ResponseStatus(HttpStatus.CREATED)
    CommerceService.Receipt purchase(@RequestBody CommerceService.Purchase purchase, Principal principal) {
        return commerce.purchase(purchase, principal.getName());
    }

    @PostMapping("/inventario/ajustes")
    CommerceService.AdjustmentResult adjust(@RequestBody CommerceService.Adjustment adjustment,
                                            Principal principal) {
        return commerce.adjust(adjustment, principal.getName());
    }

    @GetMapping("/{seccion:clientes|proveedores}")
    List<PartnerDirectory.Partner> partners(@PathVariable String seccion) {
        return directory.list(kind(seccion));
    }

    @PostMapping("/{seccion:clientes|proveedores}")
    @ResponseStatus(HttpStatus.CREATED)
    void createPartner(@PathVariable String seccion, @RequestBody PartnerDirectory.PartnerInput value) {
        directory.save(kind(seccion), null, value);
    }

    @PutMapping("/{seccion:clientes|proveedores}/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void updatePartner(@PathVariable String seccion, @PathVariable long id,
                       @RequestBody PartnerDirectory.PartnerInput value) {
        directory.save(kind(seccion), id, value);
    }

    @GetMapping("/usuarios")
    List<AccountDirectory.AccountRow> accounts() {
        return accounts.list();
    }

    @PostMapping("/usuarios")
    @ResponseStatus(HttpStatus.CREATED)
    void register(@RequestBody AccountDirectory.NewAccount account) {
        accounts.register(account);
    }

    @GetMapping("/inicio")
    Dashboard dashboard() {
        LocalDate today = LocalDate.now();
        List<CommerceRepository.DailyTotal> daily = records.salesByDay(today.minusDays(6), today);
        BigDecimal todayTotal = daily.stream().filter(row -> row.date().equals(today))
                .map(CommerceRepository.DailyTotal::total).findFirst().orElse(BigDecimal.ZERO);
        List<Product> active = products.list("", "", "").stream().filter(Product::active).toList();
        return new Dashboard(todayTotal, active.size(), alerts(active), daily, records.movements().stream().limit(8).toList());
    }

    @GetMapping("/reportes")
    Report report(@RequestParam LocalDate desde, @RequestParam LocalDate hasta) {
        ErpRules.range(desde, hasta);
        var sales = records.salesByProduct(desde, hasta);
        BigDecimal salesTotal = sales.stream().map(CommerceRepository.ProductTotal::total)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        var lowStock = alerts(products.list("", "", ""));
        return new Report(salesTotal, records.purchaseTotal(desde, hasta), sales, lowStock);
    }

    private static List<CatalogStock> alerts(List<Product> products) {
        return products.stream().filter(Product::active)
                .filter(item -> item.currentStock().signum() == 0
                        || item.currentStock().compareTo(item.minimumStock()) < 0)
                .map(item -> new CatalogStock(item.code(), item.name(), item.currentStock(), item.minimumStock()))
                .toList();
    }

    private static PartnerDirectory.Kind kind(String section) {
        return "clientes".equals(section) ? PartnerDirectory.Kind.CUSTOMER : PartnerDirectory.Kind.SUPPLIER;
    }

    @ExceptionHandler({IllegalArgumentException.class, HttpMessageNotReadableException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Map<String, String> invalid(Exception error) {
        return Map.of("mensaje", error instanceof IllegalArgumentException
                ? error.getMessage() : "Revise los datos enviados. Se requiere un objeto JSON válido.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    Map<String, String> conflict(DataIntegrityViolationException error) {
        return Map.of("mensaje", error instanceof DuplicateKeyException
                ? "Ya existe un registro con ese documento, correo o factura."
                : "Los datos entran en conflicto con un registro existente.");
    }

    record TradeOptions(List<CommerceRepository.ProductOption> products, List<PartnerDirectory.Option> partners) {}
    record CatalogStock(String code, String name, BigDecimal stock, BigDecimal minimum) {}
    record Dashboard(BigDecimal salesToday, int activeProducts, List<CatalogStock> alerts,
                     List<CommerceRepository.DailyTotal> daily, List<CommerceRepository.MovementRow> recent) {}
    record Report(BigDecimal salesTotal, BigDecimal purchasesTotal, List<CommerceRepository.ProductTotal> sales,
                  List<CatalogStock> alerts) {}
}
