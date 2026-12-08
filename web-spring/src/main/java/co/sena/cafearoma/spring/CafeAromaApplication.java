package co.sena.cafearoma.spring;

import co.sena.cafearoma.config.Database;
import co.sena.cafearoma.dao.ProductDao;
import co.sena.cafearoma.service.ProductService;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import javax.sql.DataSource;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.AbstractDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

@SpringBootApplication
public class CafeAromaApplication {
    public static void main(String[] args) {
        SpringApplication.run(CafeAromaApplication.class, args);
    }

    @Bean
    Database database() throws SQLException, IOException {
        Database database = Database.fromEnvironment();
        database.initializeDemo();
        return database;
    }

    @Bean
    ProductService productService(Database database) {
        return new ProductService(new ProductDao(database));
    }

    @Bean
    DataSource dataSource(Database database) {
        DataSource source = new AbstractDataSource() {
            @Override
            public Connection getConnection() throws SQLException {
                return database.connect();
            }

            @Override
            public Connection getConnection(String username, String password) throws SQLException {
                throw new SQLFeatureNotSupportedException("Use la configuración JDBC de la aplicación.");
            }
        };
        if (database.isDemo()) {
            new ResourceDatabasePopulator(new ClassPathResource("schema-erp-demo.sql")).execute(source);
        }
        return source;
    }
}
