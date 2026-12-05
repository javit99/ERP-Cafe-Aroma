# Catálogo React y servicios REST

El alcance de esta implementación corresponde a acceso administrativo, catálogo e inventario consultable (R01, R05 y R04). Se conserva Spring Boot, ProductService, ProductDao y el acceso JDBC. La interfaz React mantiene la navegación de catálogo, formularios, búsquedas y acciones con la paleta de GA6-AA4-EV03.

| Artefacto anterior | Aplicación |
| --- | --- |
| GA6-AA3-EV01/EV02 · Prototipo navegable | Acceso, menú, inventario y catálogo |
| GA6-AA4-EV03 · Interfaz web | Paleta, tablas y formularios |
| GA7-AA4-EV02 · Componentes front-end | LoginPage, ProductsPage, ProductTable, ProductForm e InventoryPage |
| GA7-AA3-EV01 · Diseño del módulo y modelo SQL | Entidades Product, Category e inventario, validaciones y persistencia |

El diagrama de relación de componentes es: navegador React → CatalogApi → ProductService → ProductDao → JDBC → MySQL. El perfil académico H2 utiliza el mismo servicio para ejecutar la demostración sin instalar MySQL. El caso independiente de registro e inicio de sesión se presenta en su propia evidencia.

## Construcción desde el código

Requiere JDK 17, Maven y Node.js 24. Desde la raíz de la copia del repositorio, ejecute en PowerShell:

```powershell
Push-Location ga7/aa4-frontend
npm ci
npm run build
Pop-Location
New-Item -ItemType Directory -Force web-spring/src/main/resources/static/catalogo
Copy-Item ga7/aa4-frontend/dist/* web-spring/src/main/resources/static/catalogo -Recurse -Force
mvn -pl web-spring -am clean package
```

El archivo ejecutable queda en `web-spring/target/web-spring-1.0.0.jar`. Para iniciar, configure `APP_PROFILE=demo` y establezca `APP_PASSWORD` con una clave local en la terminal. Para MySQL, ejecute por orden `sql/01_esquema_proyecto_mysql.sql` y `sql/02_datos_modulo_mysql.sql`, establezca `APP_PROFILE=mysql` y configure `DB_URL`, `DB_USER` y `DB_PASSWORD`. El front-end inicia en `http://127.0.0.1:8080/catalogo/index.html`. Use la cuenta local `admin@cafearoma.co`.

Los contratos REST están en `ga7/ENDPOINT.md`. Las pruebas se importan desde `ga7/postman/coleccion.postman_collection.json`. Establezca `claveApp` en Postman con la misma clave local empleada al iniciar la aplicación.
