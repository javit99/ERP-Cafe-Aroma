# GA8-220501096-AA1-EV01 · ERP Café Aroma

Aplicación web que integra acceso, catálogo, inventario, ventas, compras, clientes, proveedores, cuentas y reportes. React consume los servicios REST de Spring Boot bajo el mismo origen. El catálogo reutiliza el módulo JDBC de GA7. Las operaciones nuevas comparten esas tablas y agregan una bitácora de inventario.

## Ejecutar en Windows

Con Java 17 instalado, guarde `cafe-aroma-ga8.jar` junto a `ga8/INICIAR_DEMO.bat` y abra el archivo BAT. También puede ejecutarlo después de compilar el repositorio. Mantenga la terminal abierta. Use [el acceso local](http://127.0.0.1:8080/catalogo/index.html) y la cuenta inicial `admin@cafearoma.co` con la clave ingresada. Si el puerto 8080 está ocupado, detenga la instancia anterior de Café Aroma antes de iniciar esta.

La primera ejecución crea la cuenta inicial con la clave que se indica en la terminal. La base H2 del demo se conserva en `ga8/data/` para el lanzador. En siguientes arranques, la contraseña de la cuenta almacenada se conserva. Desde Usuarios puede crear una cuenta de Empleado con datos ficticios para comprobar sus permisos.

## Construcción y pruebas

Requiere JDK 17, Maven 3.9 y Node.js 24 con npm. Abra la raíz del proyecto. En Windows ejecute `.\ga8\CONSTRUIR.bat` desde PowerShell. En Linux o WSL use `bash ga8/construir.sh`. El proceso compila React, copia la distribución a los recursos de Spring Boot, ejecuta las pruebas Maven y genera `web-spring/target/web-spring-1.0.0.jar`. Los resultados JUnit aparecen en los directorios `target/surefire-reports` de cada módulo.

En Visual Studio Code abra `ga8/CafeAroma.code-workspace` y habilite el soporte para Java. Use la tarea predeterminada de compilación una vez para generar los recursos React. En **Run and Debug** use **Café Aroma con base H2 local**. Un punto de interrupción en `CommerceService.sale` permite inspeccionar cantidad, precio de catálogo y delegación de la salida al inventario. Ejecute las pruebas desde Testing o desde la terminal integrada.

## Base de datos y servidor

| Ambiente | Configuración |
| --- | --- |
| Desarrollo local | Tomcat embebido en 127.0.0.1:8080. `APP_PROFILE=demo` usa H2 con archivo de trabajo. |
| Pruebas automatizadas | JDK 17 y Maven. H2 en memoria en JUnit. Para comprobación web puede usarse otro puerto con `--server.port`. |
| Desarrollo con MySQL | Ejecute los SQL 01, 02 y 03 en orden con una cuenta administradora de la base. Configure `APP_PROFILE=mysql`, `DB_URL`, `DB_USER` y `DB_PASSWORD` con una cuenta de aplicación con permisos CRUD en esas tablas. |
| Primer arranque | Defina `APP_PASSWORD` para crear el primer administrador si no existe uno activo. Entregue la contraseña por el entorno y manténgala fuera de Git. |

Ejemplo de URL JDBC en Windows con el contenedor publicado en el puerto usado durante GA7. Reemplace el host y el puerto si su instancia usa otra configuración.

```text
jdbc:mysql://127.0.0.1:33306/erp_cafe_aroma?connectionTimeZone=LOCAL&characterEncoding=UTF-8
```

Para un despliegue HTTPS, configure TLS en el proxy y la cookie de sesión segura. El lanzador académico está enlazado a la dirección local y utiliza datos de demostración.

## Recorrido para verificar la integración

1. Cree un producto y un proveedor. Compruebe que el producto inicia con saldo cero.
2. Registre una compra recibida de 10 unidades. El inventario debe mostrar 10 y un movimiento de compra.
3. Registre una venta pagada de 3 unidades. El inventario debe mostrar 7 y un movimiento de venta.
4. Desde el perfil Administrador aplique un ajuste de -1 con motivo. Revise el saldo de 6 y la bitácora.
5. Consulte Reportes. Revise la venta por producto y descargue el CSV.
6. Cree una cuenta de Empleado, cierre sesión e ingrese con ella. Inicio, Ventas e Inventario quedan disponibles. El ajuste de inventario requiere Administrador.

Los formularios de compra y venta registran una referencia de producto por factura, según el flujo del prototipo. La base admite varios detalles por comprobante. La venta toma el precio vigente del catálogo en el servidor y la compra utiliza el costo unitario declarado. Los ajustes, compras y ventas usan transacciones. Un comprobante repetido se rechaza antes de duplicar el movimiento.

## Diseño anterior

- GA5-220501095-AA1-EV05. Mapa de navegación del ERP y perfiles de acceso.
- GA6-220501096-AA3-EV03. Base documental de las vistas, flujos R01–R10 y paleta.
- GA6-220501096-AA2-EV03. Esquema relacional del proyecto.
- GA7-220501096-AA4-EV02. Componentes React del catálogo.
- GA7-220501096-AA5-EV03. API REST, persistencia y catálogo de base.
