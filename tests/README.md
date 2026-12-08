# Comprobaciones de navegador

Requieren Node.js compatible con Playwright 1.62.1 y la aplicación arrancada.
Ejecutar dentro de esta carpeta: `npm install`, `npx playwright install chromium`
y `npm test`. Por defecto comprueba Spring en http://127.0.0.1:8080.
Para servlets definir TEST_PORTS=8081. Si ambas aplicaciones están disponibles,
usar TEST_PORTS=8081,8080. Definir TEST_APP_PASSWORD con la contraseña local de las cuentas académicas. BROWSER_EXECUTABLE permite indicar otro Chromium compatible.

Se recomienda una base de pruebas. Se crean las referencias EV-PRUEBA y
TXT-SEGURO y se eliminan al finalizar. P-001 debe existir como referencia base.
Las capturas y los resultados quedan en artifacts/. No ejecutar sobre datos de
operación. Una interrupción puede dejar las referencias de prueba registradas.

## Integración GA8 desde Chromium

Arranque el JAR integrado con una base de pruebas y una clave local de administración. Desde la carpeta tests, instale las dependencias de Playwright con `npm install` y el navegador con `npx playwright install chromium`. Configure `GA8_TEST_PASSWORD` con la misma clave local y ejecute `node ga8-browser-qa.cjs`. Opcionalmente use `GA8_TEST_URL` para otro puerto y `GA8_TEST_CAPTURES` para guardar las capturas.

El recorrido crea datos ficticios con identificadores únicos en la base de pruebas. Comprueba categorías, catálogo, contactos, compras, ventas, movimientos, reportes, CSV y permisos de la cuenta Empleado.
