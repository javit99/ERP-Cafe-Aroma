package co.sena.cafearoma.spring;

import co.sena.cafearoma.model.Category;
import co.sena.cafearoma.model.Product;
import co.sena.cafearoma.model.ProductInput;
import co.sena.cafearoma.service.ProductService;
import co.sena.cafearoma.service.ValidationException;
import java.net.URI;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CatalogApi {
    private final ProductService products;

    public CatalogApi(ProductService products) {
        this.products = products;
    }

    // La sesión del catálogo y el API comparten el control de acceso de Spring Security.
    @GetMapping("/csrf")
    CsrfToken csrf(CsrfToken token) {
        token.getToken();
        return token;
    }

    @GetMapping("/sesion")
    Map<String, String> session(HttpServletRequest request) {
        return Map.of("usuario", request.getUserPrincipal().getName(),
                "rol", request.isUserInRole("ADMIN") ? "ADMINISTRADOR" : "EMPLEADO");
    }

    @GetMapping("/categorias")
    List<Category> categories() {
        return products.categories();
    }

    @GetMapping("/productos")
    List<Product> list(@RequestParam(defaultValue = "") String q,
                       @RequestParam(defaultValue = "") String from,
                       @RequestParam(defaultValue = "") String to) {
        return products.list(q, from, to);
    }

    @GetMapping("/productos/{id}")
    Product get(@PathVariable long id) {
        return products.get(id);
    }

    @PostMapping("/productos")
    ResponseEntity<Product> create(@RequestBody ProductRequest request) {
        long id = products.create(request.input());
        return ResponseEntity.created(URI.create("/api/v1/productos/" + id)).body(products.get(id));
    }

    @PutMapping("/productos/{id}")
    Product update(@PathVariable long id, @RequestBody ProductRequest request) {
        products.update(id, request.input());
        return products.get(id);
    }

    @DeleteMapping("/productos/{id}")
    ResponseEntity<Void> delete(@PathVariable long id) {
        products.delete(id);
        return ResponseEntity.noContent().build();
    }

    // La existencia procede de inventario. Las escrituras se delegan al servicio de productos.
    @GetMapping("/inventario")
    List<StockRow> stock() {
        return products.list("", "", "").stream().map(StockRow::of).toList();
    }

    @ExceptionHandler(ValidationException.class)
    ResponseEntity<Map<String, String>> validation(ValidationException error) {
        String message = error.getMessage();
        HttpStatus status = "El producto no existe.".equals(message) ? HttpStatus.NOT_FOUND : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(Map.of("mensaje", message));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String, String>> malformed() {
        return ResponseEntity.badRequest().body(Map.of("mensaje", "Envíe un objeto JSON válido."));
    }

    record ProductRequest(String categoryId, String code, String name, String description,
                          String unit, String price, String minimumStock, Boolean active) {
        ProductInput input() {
            return new ProductInput(categoryId, code, name, description, unit, price, minimumStock,
                    active == null || active);
        }
    }

    record StockRow(long id, String code, String name, java.math.BigDecimal currentStock,
                    java.math.BigDecimal minimumStock, boolean belowMinimum) {
        static StockRow of(Product product) {
            return new StockRow(product.id(), product.code(), product.name(), product.currentStock(),
                    product.minimumStock(), product.currentStock().compareTo(product.minimumStock()) < 0);
        }
    }
}
