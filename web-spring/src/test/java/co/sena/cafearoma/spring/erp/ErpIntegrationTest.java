package co.sena.cafearoma.spring.erp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import com.fasterxml.jackson.databind.ObjectMapper;
import co.sena.cafearoma.model.ProductInput;
import co.sena.cafearoma.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@AutoConfigureMockMvc
@SpringBootTest(properties = "APP_PASSWORD=integration-test-password")
class ErpIntegrationTest {
    private static final String ADMIN = "admin@cafearoma.co";
    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate db;
    @Autowired private ProductService products;
    @Autowired private AccountDirectory accounts;
    @Autowired private PasswordEncoder passwords;
    @Autowired private ObjectMapper json;
    @Autowired private CommerceService commerce;

    @Test
    void purchaseSaleAndAdjustmentShareTheSameStock() throws Exception {
        long item = product("GA8-FLOW");
        long supplier = supplier("900001");
        mvc.perform(post("/api/v1/clientes").with(admin()).with(csrf()).contentType("application/json")
                        .content(json.writeValueAsString(partner("300001", "Cliente de prueba"))))
                .andExpect(status().isCreated());
        long client = rowId("SELECT id_cliente FROM cliente WHERE numero_documento = '300001'");
        mvc.perform(put("/api/v1/clientes/" + client).with(admin()).with(csrf()).contentType("application/json")
                        .content(json.writeValueAsString(partner("300001", "Cliente actualizado"))))
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/v1/compras").with(admin()).with(csrf()).contentType("application/json")
                        .content(json.writeValueAsString(new CommerceService.Purchase("C-FLOW", supplier, item,
                                BigDecimal.TEN, BigDecimal.valueOf(4.50)))))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.stock").value(10));

        mvc.perform(post("/api/v1/ventas").with(admin()).with(csrf()).contentType("application/json")
                        .content(sale("V-FLOW", client, item, 3)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.total").value(37.5))
                .andExpect(jsonPath("$.stock").value(7));

        mvc.perform(post("/api/v1/inventario/ajustes").with(admin()).with(csrf()).contentType("application/json")
                        .content(json.writeValueAsString(new CommerceService.Adjustment(item,
                                BigDecimal.valueOf(-1), "Conteo de prueba"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.stock").value(6));

        assertEquals(new BigDecimal("6.00"), products.get(item).currentStock());
        assertEquals(3, db.queryForObject("SELECT COUNT(*) FROM movimiento_inventario WHERE id_producto = ?",
                Integer.class, item));
        mvc.perform(get("/api/v1/ventas").with(admin())).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.invoice == 'V-FLOW')].partner").value("Cliente actualizado"));
        String today = LocalDate.now().toString();
        mvc.perform(get("/api/v1/reportes").param("desde", today).param("hasta", today).with(admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.sales[?(@.code == 'GA8-FLOW')].quantity").value(3.0));
    }

    @Test
    void insufficientStockRollsBackTheSaleAndItsDetail() throws Exception {
        long item = product("GA8-ROLLBACK");
        mvc.perform(post("/api/v1/ventas").with(admin()).with(csrf()).contentType("application/json")
                        .content(sale("V-SIN-STOCK", null, item, 1)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.mensaje").value("Existencias insuficientes."));
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM venta WHERE numero_factura = 'V-SIN-STOCK'", Integer.class));
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM detalle_venta WHERE id_producto = ?", Integer.class, item));
        assertEquals(new BigDecimal("0.00"), products.get(item).currentStock());
    }

    @Test
    void duplicateInvoiceDoesNotIncreaseStockTwice() throws Exception {
        long item = product("GA8-DUP");
        long supplier = supplier("900002");
        byte[] body = json.writeValueAsBytes(new CommerceService.Purchase("C-DUP", supplier, item,
                BigDecimal.ONE, BigDecimal.ONE));
        mvc.perform(post("/api/v1/compras").with(admin()).with(csrf()).contentType("application/json").content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/compras").with(admin()).with(csrf()).contentType("application/json").content(body))
                .andExpect(status().isConflict());
        assertEquals(new BigDecimal("1.00"), products.get(item).currentStock());
    }

    @Test
    void simultaneousSalesCannotConsumeTheSameUnits() throws Exception {
        long item = product("GA8-CONCURRENT");
        commerce.adjust(new CommerceService.Adjustment(item, BigDecimal.ONE, "Inventario inicial de prueba"), ADMIN);
        ExecutorService threads = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            var first = threads.submit(() -> attemptSale(start, item, "V-CONCURRENT-1"));
            var second = threads.submit(() -> attemptSale(start, item, "V-CONCURRENT-2"));
            start.countDown();
            assertTrue(first.get(10, TimeUnit.SECONDS) ^ second.get(10, TimeUnit.SECONDS));
            assertEquals(new BigDecimal("0.00"), products.get(item).currentStock());
            assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM detalle_venta WHERE id_producto = ?", Integer.class, item));
        } finally {
            threads.shutdownNow();
        }
    }

    @Test
    void accountIsPersistedWithHashAndEmployeePermissionsAreEnforced() throws Exception {
        var account = new AccountDirectory.NewAccount("Cuenta", "Prueba", "42101", LocalDate.of(1999, 1, 20),
                "empleado@example.com", "local-test-2026", AccountDirectory.Role.EMPLEADO);
        mvc.perform(post("/api/v1/usuarios").with(admin()).with(csrf()).contentType("application/json")
                        .content(json.writeValueAsBytes(account))).andExpect(status().isCreated());
        String stored = accounts.loadUserByUsername(account.email()).getPassword();
        assertFalse(stored.equals(account.password()));
        assertTrue(passwords.matches(account.password(), stored));

        var login = mvc.perform(formLogin("/login").user("email", account.email()).password(account.password()))
                .andExpect(status().is3xxRedirection()).andReturn();
        var employeeSession = (org.springframework.mock.web.MockHttpSession) login.getRequest().getSession(false);
        mvc.perform(get("/api/v1/sesion").session(employeeSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("EMPLEADO"));
        mvc.perform(get("/api/v1/inventario").session(employeeSession)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/ventas/opciones").session(employeeSession)).andExpect(status().isOk());
        for (String resource : new String[]{"productos", "compras", "clientes", "proveedores", "usuarios", "reportes"}) {
            mvc.perform(get("/api/v1/" + resource).session(employeeSession)).andExpect(status().isForbidden());
        }
        mvc.perform(post("/api/v1/inventario/ajustes").session(employeeSession).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void authenticationAndCsrfAreRequired() throws Exception {
        mvc.perform(get("/api/v1/inicio")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/ventas").with(admin()).contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/inicio").with(admin())).andExpect(status().isOk())
                .andExpect(jsonPath("$.activeProducts").isNumber());
    }

    private boolean attemptSale(CountDownLatch start, long item, String invoice) throws InterruptedException {
        start.await();
        try {
            commerce.sale(new CommerceService.Sale(invoice, null, item, BigDecimal.ONE, "EFECTIVO"), ADMIN);
            return true;
        } catch (IllegalArgumentException expected) {
            assertEquals("Existencias insuficientes.", expected.getMessage());
            return false;
        }
    }

    private long product(String code) {
        String category = String.valueOf(products.categories().get(0).id());
        return products.create(new ProductInput(category, code, "Café de prueba", "", "unidad", "12.50", "2", true));
    }

    private long supplier(String document) {
        db.update("INSERT INTO proveedor(tipo_documento, numero_documento, razon_social) VALUES ('NIT', ?, ?)",
                document, "Proveedor de prueba");
        return db.queryForObject("SELECT id_proveedor FROM proveedor WHERE numero_documento = ?", Long.class, document);
    }

    private long rowId(String sql) {
        return db.queryForObject(sql, Long.class);
    }

    private String sale(String invoice, Long client, long item, int quantity) throws Exception {
        return json.writeValueAsString(new CommerceService.Sale(invoice, client, item,
                BigDecimal.valueOf(quantity), "EFECTIVO"));
    }

    private static PartnerDirectory.PartnerInput partner(String document, String name) {
        return new PartnerDirectory.PartnerInput("CC", document, name, null, null, null, null, true);
    }

    private static RequestPostProcessor admin() {
        return user(ADMIN).roles("ADMIN");
    }
}
