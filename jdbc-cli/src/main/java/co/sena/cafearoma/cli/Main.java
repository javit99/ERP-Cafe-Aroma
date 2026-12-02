package co.sena.cafearoma.cli;
import co.sena.cafearoma.config.Database;
import co.sena.cafearoma.dao.ProductDao;
import co.sena.cafearoma.model.ProductInput;
import co.sena.cafearoma.service.ProductService;
import java.util.Scanner;

public final class Main {
    private static final Scanner INPUT = new Scanner(System.in, java.nio.charset.StandardCharsets.UTF_8);
    private static String ask(String label) { System.out.print(label + ": "); return INPUT.nextLine(); }
    private static ProductInput form() {
        return new ProductInput(ask("ID categoría"), ask("Código"), ask("Nombre"), ask("Descripción"),
                ask("Unidad (unidad, gramo, kilogramo, litro, mililitro, paquete)"), ask("Precio"), ask("Mínimo"),
                !ask("Activo (s/n)").equalsIgnoreCase("n"));
    }
    public static void main(String[] args) throws Exception {
        Database database = Database.fromEnvironment(); database.initializeDemo();
        ProductService service = new ProductService(new ProductDao(database));
        System.out.println("ERP Café Aroma | Catálogo de productos");
        while (true) {
            System.out.println("\n1 Consultar | 2 Insertar | 3 Actualizar | 4 Eliminar | 5 Categorías | 0 Salir");
            String option = ask("Opción");
            try {
                switch (option) {
                    case "0": return;
                    case "1":
                        var rows = service.list(ask("Buscar código o nombre (vacío = todos)"), "", "");
                        rows.forEach(p -> System.out.printf("%d | %s | %s | %s | $%s | stock %s%n", p.id(), p.code(), p.name(), p.categoryName(), p.price(), p.currentStock()));
                        System.out.println("Total: " + rows.size()); break;
                    case "2": System.out.println("Producto creado: " + service.create(form())); break;
                    case "3": service.update(Long.parseLong(ask("ID producto")), form()); System.out.println("Producto actualizado."); break;
                    case "4":
                        long id = Long.parseLong(ask("ID producto"));
                        if (ask("Escriba ELIMINAR para confirmar").equals("ELIMINAR")) { service.delete(id); System.out.println("Producto eliminado."); }
                        break;
                    case "5": service.categories().forEach(c -> System.out.println(c.id() + " | " + c.name())); break;
                    default: System.out.println("Seleccione una opción del menú.");
                }
            } catch (RuntimeException ex) { System.out.println("Operación rechazada: " + ex.getMessage()); }
        }
    }
}
