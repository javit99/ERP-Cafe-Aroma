package co.sena.cafearoma;

import co.sena.cafearoma.config.Database;
import co.sena.cafearoma.dao.ProductDao;
import co.sena.cafearoma.model.ProductInput;
import co.sena.cafearoma.service.ProductService;
import co.sena.cafearoma.service.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static org.junit.jupiter.api.Assertions.*;

/** Prueba optativa contra un esquema MySQL de pruebas creado con los SQL incluidos. */
@EnabledIfEnvironmentVariable(named="RUN_MYSQL_TESTS", matches="true")
class JdbcMysqlTest {
    @Test void mysqlConnectorCompletesCrudAndRejectsDuplicate() throws Exception {
        Database database=Database.fromEnvironment();
        try(var connection=database.connect()) {
            System.out.println("Motor real: "+connection.getMetaData().getDatabaseProductName()+" "+connection.getMetaData().getDatabaseProductVersion());
            System.out.println("Driver: "+connection.getMetaData().getDriverName()+" "+connection.getMetaData().getDriverVersion());
        }
        ProductService service=new ProductService(new ProductDao(database));
        String category=Long.toString(service.categories().get(0).id());
        String code="IT-"+System.currentTimeMillis();
        long id=service.create(new ProductInput(category,code,"Café integración","JDBC real","unidad","5500.50","2",true));
        try {
            assertEquals(code,service.get(id).code());
            assertEquals(1,service.list(code,"","").size());
            assertThrows(ValidationException.class,()->service.create(new ProductInput(category,code,"Duplicado","","unidad","1","0",true)));
            service.update(id,new ProductInput(category,code,"Café actualizado","JDBC real","unidad","6000","3",true));
            assertEquals("6000.00",service.get(id).price().toPlainString());
        } finally {service.delete(id);}
        assertEquals(0,service.list(code,"","").size());
    }
}
