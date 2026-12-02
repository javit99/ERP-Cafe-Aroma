package co.sena.cafearoma.web;
import co.sena.cafearoma.model.ProductInput;
import co.sena.cafearoma.service.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
public final class ProductServlet extends HttpServlet {
    private ProductService service() { return (ProductService) getServletContext().getAttribute("products"); }
    private long id(HttpServletRequest req) {
        try { long id = Long.parseLong(req.getParameter("id")); if (id <= 0) { throw new NumberFormatException(); } return id; }
        catch (NumberFormatException ex) { throw new ValidationException("Identificador inválido."); }
    }
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String action = req.getParameter("action");
        try {
            if ("new".equals(action) || "edit".equals(action)) {
                if ("edit".equals(action)) { req.setAttribute("product", service().get(id(req))); }
                req.setAttribute("categories", service().categories()); req.setAttribute("units", ProductService.UNITS);
                req.getRequestDispatcher("/WEB-INF/views/form.jsp").forward(req, res); return;
            }
            if ("delete".equals(action)) {
                req.setAttribute("product", service().get(id(req)));
                req.getRequestDispatcher("/WEB-INF/views/delete.jsp").forward(req, res); return;
            }
            req.setAttribute("rows", service().list(req.getParameter("q"), req.getParameter("from"), req.getParameter("to")));
        } catch (ValidationException ex) { req.setAttribute("error", ex.getMessage()); res.setStatus(400); }
        req.getRequestDispatcher("/WEB-INF/views/list.jsp").forward(req, res);
    }
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String action = req.getParameter("action");
        try {
            if ("delete".equals(action)) { service().delete(id(req)); }
            else {
                ProductInput input = new ProductInput(req.getParameter("categoryId"), req.getParameter("code"), req.getParameter("name"),
                        req.getParameter("description"), req.getParameter("unit"), req.getParameter("price"), req.getParameter("minimumStock"), "true".equals(req.getParameter("active")));
                if ("create".equals(action)) { service().create(input); }
                else if ("update".equals(action)) { service().update(id(req), input); }
                else { throw new ValidationException("Operación inválida."); }
            }
            req.getSession().setAttribute("flash", "Operación guardada correctamente.");
            res.sendRedirect(req.getContextPath() + "/productos");
        } catch (ValidationException ex) {
            req.setAttribute("error", ex.getMessage()); res.setStatus(400);
            if (!"delete".equals(action)) {
                req.setAttribute("categories", service().categories()); req.setAttribute("units", ProductService.UNITS);
                req.setAttribute("posted", true); req.getRequestDispatcher("/WEB-INF/views/form.jsp").forward(req, res);
            } else { req.setAttribute("rows", service().list("", "", "")); req.getRequestDispatcher("/WEB-INF/views/list.jsp").forward(req, res); }
        }
    }
}
