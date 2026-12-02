# Relación con los artefactos de ERP Café Aroma

## Requerimientos atendidos

| Requerimiento | Aplicación en el módulo |
| --- | --- |
| R05 Catálogo de productos | Consultar, registrar, editar y eliminar referencias con las restricciones del negocio. |
| R04 Inventario | Consultar stock y mínimo; crear inventario inicial al registrar el producto. Los ajustes de existencias pertenecen al módulo de inventario. |
| R01 Acceso de usuarios | Restringir el catálogo web al administrador mediante una sesión de módulo. |

El diseño de datos toma como base el SQL aprobado de GA6 AA2 EV03. Conserva los
atributos y llaves de categoría, producto e inventario, y las relaciones
restrictivas desde los detalles de compra y venta. `precio_venta` y
`stock_minimo` siguen siendo DECIMAL(12,2); `stock_actual` pertenece a inventario.

La interfaz retoma la paleta espresso, terracota y crema de GA6 AA4 EV03. El
catálogo presenta código, nombre, categoría, precio, existencias, mínimo y estado.
Los formularios asocian etiquetas a los campos, conservan datos tras errores y
se adaptan a pantallas pequeñas.

La capa JDBC representa el patrón de acceso a datos del módulo. Las clases
Product y Category corresponden a los datos del dominio; ProductDao ejecuta SQL;
ProductService valida las reglas; los controladores web solo coordinan las
solicitudes y las vistas. Los casos de uso son consultar, registrar, editar,
filtrar y eliminar un producto. Las historias HU P01 a HU P06 se describen en el
informe de pruebas y se vinculan allí con capturas reales de cada operación.

El trabajo amplía el CRUD solicitado sin presentar como terminados los otros
módulos del ERP. El acceso académico utiliza dos perfiles de práctica; la
integración completa con cuentas persistidas y los movimientos comerciales
forman parte del desarrollo general del proyecto.
