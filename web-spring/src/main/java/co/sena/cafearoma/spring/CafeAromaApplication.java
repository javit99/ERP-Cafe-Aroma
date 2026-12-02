package co.sena.cafearoma.spring;
import co.sena.cafearoma.config.Database;
import co.sena.cafearoma.dao.ProductDao;
import co.sena.cafearoma.service.ProductService;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
@SpringBootApplication
public class CafeAromaApplication {
    public static void main(String[] args) { SpringApplication.run(CafeAromaApplication.class, args); }
    @Bean ProductService productService() throws Exception {
        Database database = Database.fromEnvironment(); database.initializeDemo();
        return new ProductService(new ProductDao(database));
    }
}
