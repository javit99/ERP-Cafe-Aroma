package co.sena.cafearoma;

import co.sena.cafearoma.config.Database;
import co.sena.cafearoma.dao.ProductDao;
import co.sena.cafearoma.model.*;
import co.sena.cafearoma.service.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import java.sql.*;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class ProductServiceTest {
    Database db; ProductService service;
    ProductInput input(String code, String name, String price, String minimum) {
        return new ProductInput("1",code,name,"Café & pan <especial>","unidad",price,minimum,true);
    }
    @BeforeEach void setup() throws Exception {
        db = new Database("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","sa","");
        db.initializeDemo(); service=new ProductService(new ProductDao(db));
    }
    @Test void insertCreatesInventoryAndGeneratedKey() throws Exception {
        long id=service.create(input("N-01","Café orgánico","12500.50","2"));
        var p=service.get(id);assertEquals("N-01",p.code());assertEquals("12500.50",p.price().toPlainString());
        assertEquals(0,p.currentStock().signum());assertNotNull(p.updatedAt());
    }
    @Test void duplicateCodeRollsBackInventory() throws Exception {
        service.create(input("REP","Primero","1","0"));
        assertThrows(ValidationException.class,()->service.create(input("REP","Segundo","1","0")));
        try(Connection c=db.connect(); Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT (SELECT COUNT(*) FROM producto),(SELECT COUNT(*) FROM inventario)")){
            r.next();assertEquals(r.getInt(1),r.getInt(2));assertEquals(2,r.getInt(1));
        }
    }
    @Test void updatePreservesStockAndChangesPrice() throws Exception {
        long id=service.create(input("EDIT","Original","5","1"));
        try(Connection c=db.connect();PreparedStatement s=c.prepareStatement("UPDATE inventario SET stock_actual=8 WHERE id_producto=?")){s.setLong(1,id);s.executeUpdate();}
        service.update(id,input("EDIT","Actualizado","7.25","2"));
        assertEquals("Actualizado",service.get(id).name());assertEquals("8.00",service.get(id).currentStock().toPlainString());
    }
    @Test void deleteRemovesBothRows() {
        long id=service.create(input("DEL","Temporal","1","0"));service.delete(id);
        assertThrows(ValidationException.class,()->service.get(id));assertEquals(1,service.list("","","").size());
    }
    @Test void stockPreventsDeletion() throws Exception {
        long id=service.create(input("STOCK","Con stock","1","0"));
        try(Connection c=db.connect();PreparedStatement s=c.prepareStatement("UPDATE inventario SET stock_actual=1 WHERE id_producto=?")){s.setLong(1,id);s.executeUpdate();}
        assertThrows(ValidationException.class,()->service.delete(id));assertNotNull(service.get(id));
    }
    @Test void historicalForeignKeyRollsBackInventoryDeletion() throws Exception {
        long id=service.create(input("HIST","Con venta","1","0"));
        try(Connection c=db.connect();Statement s=c.createStatement()){
            s.execute("CREATE TABLE detalle_venta_prueba(id BIGINT PRIMARY KEY,id_producto BIGINT REFERENCES producto(id_producto))");
            s.execute("INSERT INTO detalle_venta_prueba VALUES(1,"+id+")");
        }
        assertThrows(ValidationException.class,()->service.delete(id));assertNotNull(service.get(id));
    }
    @Test void missingCategoryDoesNotCreateRows() {
        var i=new ProductInput("999","CAT","Sin categoría","","unidad","1","0",true);
        assertThrows(ValidationException.class,()->service.create(i));assertEquals(1,service.list("","","").size());
    }
    @Test void queryUsesParametersAndLiteralWildcards() {
        assertEquals(0,service.list("' OR 1=1 --","","").size());
        assertEquals(0,service.list("%","","").size());
        assertEquals(1,service.list("P-001","","").size());
    }
    @Test void impossibleAndReversedDatesAreRejected() {
        assertThrows(ValidationException.class,()->service.list("","2026-02-30",""));
        assertThrows(ValidationException.class,()->service.list("","2026-10-30","2026-01-01"));
        assertThrows(ValidationException.class,()->service.list("","30/10/2026",""));
        assertThrows(ValidationException.class,()->service.list("","","9999-12-31"));
    }
    @Test void dateRangeFiltersRecords() {
        assertEquals(0,service.list("","1900-01-01","1900-01-02").size());
        assertEquals(1,service.list("","1900-01-01","9998-12-31").size());
    }
    @Test void unicodeAndSpecialTextAreKeptAsData() {
        long id=service.create(input("ESP","Café Ñandú & Té <especial>","1.99","0"));
        assertEquals("Café Ñandú & Té <especial>",service.get(id).name());
    }
    @ParameterizedTest @CsvSource({"'','Nombre',1,0","BAD@,Nombre,1,0","BIEN,'',1,0","BIEN,Nombre,-1,0","BIEN,Nombre,0.001,0","BIEN,Nombre,10000000000,0","BIEN,Nombre,NaN,0","BIEN,Nombre,1,-1","BIEN,Nombre,1,1.001"})
    void invalidInputsAreRejected(String code,String name,String price,String minimum) {
        assertThrows(ValidationException.class,()->service.create(input(code,name,price,minimum)));
    }
    @Test void lengthsAreCheckedAtServer() {
        assertThrows(ValidationException.class,()->service.create(input("X".repeat(31),"Nombre","1","0")));
        assertThrows(ValidationException.class,()->service.create(input("BIEN","X".repeat(101),"1","0")));
        assertThrows(ValidationException.class,()->service.create(new ProductInput("1","BIEN","Nombre","X".repeat(256),"unidad","1","0",true)));
    }
    @Test void boundaryLengthsAndAmountsAreAccepted() {
        long id=service.create(new ProductInput("1","X".repeat(30),"N".repeat(100),"D".repeat(255),"unidad","9999999999.99","0",true));
        assertEquals(30,service.get(id).code().length());
    }
    @Test void missingProductCannotBeUpdatedOrDeleted() {
        assertThrows(ValidationException.class,()->service.update(999,input("A","A","1","0")));
        assertThrows(ValidationException.class,()->service.delete(999));
    }
    @Test void inactiveStateIsStored() {
        long id=service.create(new ProductInput("1","INAC","Inactivo","","unidad","0","0",false));
        assertFalse(service.get(id).active());
    }
}
