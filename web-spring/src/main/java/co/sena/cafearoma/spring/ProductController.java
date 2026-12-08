package co.sena.cafearoma.spring;
import co.sena.cafearoma.service.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.servlet.http.HttpServletResponse;
@Controller
public class ProductController {
    private final ProductService service;
    public ProductController(ProductService service) { this.service = service; }
    @GetMapping("/login") public String login() { return "login"; }
    @GetMapping("/") public String home() { return "redirect:/catalogo/index.html"; }
    @GetMapping("/productos")
    public String list(@RequestParam(defaultValue="") String q, @RequestParam(defaultValue="") String from,
            @RequestParam(defaultValue="") String to, Model model, HttpServletResponse response) {
        model.addAttribute("q", q); model.addAttribute("from", from); model.addAttribute("to", to);
        try { model.addAttribute("rows", service.list(q, from, to)); }
        catch (ValidationException ex) { model.addAttribute("error", ex.getMessage()); model.addAttribute("rows", java.util.List.of()); response.setStatus(400); }
        return "list";
    }
    @GetMapping("/productos/nuevo") public String createForm(Model model) {
        model.addAttribute("form", new ProductForm()); return form(model, 0);
    }
    @GetMapping("/productos/{id}/editar") public String editForm(@PathVariable long id, Model model) {
        model.addAttribute("form", ProductForm.from(service.get(id))); return form(model, id);
    }
    @PostMapping("/productos") public String create(@ModelAttribute("form") ProductForm product, Model model,
            RedirectAttributes redirect, HttpServletResponse response) {
        try { service.create(product.input()); redirect.addFlashAttribute("flash", "Producto creado correctamente."); return "redirect:/productos"; }
        catch (ValidationException ex) { model.addAttribute("error", ex.getMessage()); response.setStatus(400); return form(model, 0); }
    }
    @PostMapping("/productos/{id}") public String update(@PathVariable long id, @ModelAttribute("form") ProductForm product,
            Model model, RedirectAttributes redirect, HttpServletResponse response) {
        try { service.update(id, product.input()); redirect.addFlashAttribute("flash", "Producto actualizado correctamente."); return "redirect:/productos"; }
        catch (ValidationException ex) { model.addAttribute("error", ex.getMessage()); response.setStatus(400); return form(model, id); }
    }
    @GetMapping("/productos/{id}/eliminar") public String deleteForm(@PathVariable long id, Model model) {
        model.addAttribute("product", service.get(id)); return "delete";
    }
    @PostMapping("/productos/{id}/eliminar") public String delete(@PathVariable long id, Model model,
            RedirectAttributes redirect, HttpServletResponse response) {
        try { service.delete(id); redirect.addFlashAttribute("flash", "Producto eliminado correctamente."); return "redirect:/productos"; }
        catch (ValidationException ex) { model.addAttribute("error", ex.getMessage()); model.addAttribute("rows", service.list("", "", "")); response.setStatus(400); return "list"; }
    }
    private String form(Model model, long id) {
        model.addAttribute("id", id); model.addAttribute("categories", service.categories()); model.addAttribute("units", ProductService.UNITS); return "form";
    }
    @ExceptionHandler(ValidationException.class) public String invalid(ValidationException ex, Model model, HttpServletResponse response) {
        model.addAttribute("message", ex.getMessage()); response.setStatus(404); return "error";
    }
}
