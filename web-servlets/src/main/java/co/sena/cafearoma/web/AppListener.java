package co.sena.cafearoma.web;
import co.sena.cafearoma.config.Database;
import co.sena.cafearoma.dao.ProductDao;
import co.sena.cafearoma.service.ProductService;
import jakarta.servlet.*;
public final class AppListener implements ServletContextListener {
    @Override public void contextInitialized(ServletContextEvent event) {
        try {
            Database database = Database.fromEnvironment(); database.initializeDemo();
            event.getServletContext().setAttribute("products", new ProductService(new ProductDao(database)));
        } catch (Exception ex) { throw new IllegalStateException("No se pudo abrir la base de datos.", ex); }
    }
}
