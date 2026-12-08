# ERP Café Aroma

La aplicación web integrada se documenta en [GA8-AA1-EV01](ga8/README.md).


Módulo de productos e inventario · AA3-EV01: Aplicación web con Spring Boot.

Aprendiz: Javier Andres Guerrero Toro · Ficha 3336092 · SENA.

Repositorio: https://github.com/javit99/ERP-Cafe-Aroma

## Versiones del proyecto

Cada evidencia tiene una rama con el código correspondiente:

| Rama | Implementación |
| --- | --- |
| AA2-EV01 | JDBC y CRUD en consola |
| AA2-EV02 | Formularios HTML, servlets GET/POST y JSP |
| AA3-EV01 | Spring Boot, Spring MVC, Security y Thymeleaf |

`main` contiene el desarrollo más reciente de estas tres etapas.

## Módulos de esta versión

- `core`
- `jdbc-cli`
- `web-servlets`
- `web-spring`

`core` conserva las entidades, las validaciones y el acceso JDBC. Las existencias
permanecen en `inventario`, separadas de los datos comerciales de `producto`.
Las operaciones que afectan ambas tablas se confirman mediante una transacción.

## Compilación

Requisitos: Java 17 compatible o superior y Maven 3.6.3 o superior.

```text
mvn clean package
```

Las pruebas de servicio utilizan H2. La comprobación contra MySQL se activa
con RUN_MYSQL_TESTS=true y una conexión de pruebas configurada en el entorno.

## Conexión con MySQL

Ejecutar en orden `sql/01_esquema_proyecto_mysql.sql` y
`sql/02_datos_modulo_mysql.sql`. Los scripts no eliminan bases ni tablas.
Si ya existe el esquema, verificar sus columnas y restricciones.

Configurar APP_PROFILE=mysql, DB_URL, DB_USER y DB_PASSWORD en el entorno.
Las versiones web también requieren APP_PASSWORD para el acceso académico.
Las credenciales de base de datos no se guardan en el código.

Ejemplo de URL de conexión:

```text
jdbc:mysql://localhost:3306/erp_cafe_aroma?connectionTimeZone=LOCAL&characterEncoding=UTF-8
```

Para el perfil de práctica sin servidor, usar APP_PROFILE=demo; este perfil
utiliza H2 mediante JDBC y no debe presentarse como una conexión con MySQL.

## Ejecución

Las entregas ZIP incluyen ejecutables compilados y lanzadores .bat para Windows.
Para iniciar desde el código compilado:

- Consola: `java -jar jdbc-cli/target/jdbc-cli-1.0.0.jar`.
- Servlets: dentro de `web-servlets`, usar en Windows
  `java -cp "target/classes;target/lib/*" co.sena.cafearoma.web.Launcher`.
  En Linux se usa `:` como separador de la ruta de clases.
- Spring: `java -jar web-spring/target/web-spring-1.0.0.jar`.

Ejecutar únicamente los módulos incluidos en la versión seleccionada.
La aplicación de servlets abre el puerto 8081 y la de Spring el 8080.
La cuenta administrativa del módulo es admin@cafearoma.co. Su contraseña
debe definirse localmente mediante APP_PASSWORD en ambos perfiles.

## Reglas principales

- Código único de hasta 30 letras, números o guiones.
- Nombre de hasta 100 caracteres y descripción de hasta 255.
- Precio y mínimo no negativos, con máximo dos decimales.
- Categoría activa y existente.
- Producto nuevo con inventario inicial en cero.
- Edición comercial sin modificar las existencias.
- Eliminación solo sin existencias y sin movimientos relacionados.
- Búsquedas con parámetros y fechas de actualización válidas.

La documentación del diseño y del estándar está en `docs/`.
