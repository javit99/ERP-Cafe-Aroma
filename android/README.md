# ERP Café Aroma para Android

**GA8-220501096-AA2-EV02**. Aplicación nativa en Kotlin para el ERP Café Aroma. La aplicación consulta y registra operaciones sobre el mismo servidor Spring Boot de la versión web. Conserva la paleta y las pantallas de acceso, registro administrativo, errores y panel de la GA5.

## Ejecutar la demostración

1. Extraiga la entrega y ejecute `servidor-demo\INICIAR_SERVIDOR.bat` con Java 17 o posterior. Defina una contraseña de al menos 8 caracteres y deje abierta la terminal. En una base nueva se crea la cuenta `admin@cafearoma.co`.
2. Abra Android Studio y en **Device Manager** inicie un dispositivo virtual Android 8.0 o posterior. Arrastre `Cafe_Aroma_Movil.apk` a la ventana del emulador. También puede ejecutar `adb install -r Cafe_Aroma_Movil.apk` desde la carpeta del archivo.
3. Abra **ERP Café Aroma** e ingrese el correo y la contraseña que indicó al iniciar el servidor. La dirección predeterminada es `http://10.0.2.2:8080`.
4. Para revisar el flujo comercial, cree un proveedor activo, seleccione un producto activo y registre una compra recibida. Consulte Inventario, registre una venta y revise los movimientos y el reporte del día.

Con un teléfono conectado por USB y reconocido por ADB, ejecute `adb reverse tcp:8080 tcp:8080` y elija **Configurar servidor** para ingresar `http://127.0.0.1:8080`. Android 8.0 o posterior puede instalar este APK de prueba. La API de un despliegue externo debe usar HTTPS.

## Compilar y ejecutar pruebas

Abra esta carpeta en Android Studio. Seleccione un JDK compatible con Gradle (se comprobó con OpenJDK 21) y configure **SDK Manager** con Android SDK Platform 35, Build-Tools 35.0.0 y Platform-Tools. La app usa Kotlin 2.0.21, AGP 8.7.3 y Gradle 8.9. Compila con SDK 35, apunta a API 34 y admite desde API 26.

Desde PowerShell en la raíz Android:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

En Linux o macOS use `./gradlew testDebugUnitTest assembleDebug`. El APK se genera en `app/build/outputs/apk/debug/` y los resultados JUnit en `app/build/test-results/testDebugUnitTest/`. Las pruebas unitarias se ejecutan en la JVM con respuestas HTTP controladas. Para la prueba integrada, inicie el servidor, instale el APK y compruebe las operaciones desde Android.

## Capas y permisos

| Paquete o recurso | Responsabilidad |
| --- | --- |
| `MainActivity` y `res` | Navegación por perfil, pantallas XML, progreso y recuperación de errores. |
| `presentation` | Vistas reutilizables, formularios y pantallas comerciales, catálogo, contactos y reportes. |
| `domain` | Roles, módulos, entradas, validaciones y exportación CSV. |
| `data` | Repositorio de servicios REST, conexión y sesión HTTP. |

El Administrador gestiona los ocho módulos. El Empleado consulta el catálogo y los clientes habilitados para ventas, revisa inventario y movimientos, registra ventas y consulta el resumen operativo. El servidor aplica sus propias reglas de acceso y valida cada escritura. La sesión HTTP se mantiene en memoria durante el uso y la dirección del servidor se guarda como configuración local.

El perfil de demostración utiliza H2 y Tomcat en el puerto 8080. Para MySQL, configure `APP_PROFILE`, `DB_URL`, `DB_USER` y `DB_PASSWORD` como indica la guía del servidor. Los SQL 01, 02 y 03 se aplican antes del primer arranque con MySQL. Entregue la contraseña inicial por `APP_PASSWORD` en una base nueva. Las rutas existentes están documentadas en `ga8/ENDPOINTS.md` del repositorio.

Los diagramas editables se encuentran en `docs/diagramas/`. Las credenciales de demostración se establecen al iniciar el servidor.
