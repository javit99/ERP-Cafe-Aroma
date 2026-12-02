# Estándar de codificación aplicado

- Java 17, UTF-8 y sangría de cuatro espacios.
- Paquetes en minúsculas: co.sena.cafearoma.model, dao, service, config, cli, web
  y spring. La estructura de carpetas corresponde al paquete.
- Clases y registros en PascalCase: Product, ProductDao, ProductService.
- Métodos y variables en camelCase: minimumStock, categoryId, create, update.
- Constantes en UPPER_SNAKE_CASE; atributos SQL en snake_case, según el modelo.
- BigDecimal para cantidades monetarias y de inventario; no usar double para dinero.
- PreparedStatement con parámetros; try-with-resources para cerrar JDBC.
- Commit y rollback explícitos en las operaciones que afectan varias tablas.
- Comentarios para explicar transacciones, restricciones o límites del módulo.
- Ninguna contraseña MySQL dentro del código o del historial.
- Validaciones en servicio; la validación HTML no reemplaza la del servidor.
- GET para consulta y presentación; POST para inserción, edición, borrado y salida.
- ProductForm y ProductInput separan los valores recibidos del modelo persistido.
- Las vistas usan c:out en JSP y th:text/th:field en Thymeleaf para escapar texto.
- Pruebas con nombres que expresan la regla verificada y datos aislados por caso.
