# Servicios de registro e inicio de sesión

Base local `http://127.0.0.1:8091`. Los POST reciben `Content-Type: application/json`.

| Método y ruta | Entrada | Respuesta |
| --- | --- | --- |
| GET /salud | Sin parámetros | 200 y objeto con `estado` |
| POST /api/v1/registro | `usuario`, `contrasena` | 201 con `mensaje` y `usuario`. 409 si la cuenta existe |
| POST /api/v1/login | `usuario`, `contrasena` | 200 con «Autenticación satisfactoria.» y el usuario. 401 con «Error en la autenticación.» para credenciales incorrectas |

El usuario admite de 3 a 40 letras ASCII, números, puntos, guiones o guiones bajos, y se normaliza a minúsculas. La contraseña admite de 12 a 128 caracteres. Se registra un usuario con una contraseña de prueba elegida para esa ejecución. El servicio devuelve 400 por datos inválidos o JSON mal formado, 413 por tamaño excesivo y 415 por tipo de contenido incorrecto. Devuelve 404 si la ruta no existe y 405 si el método no está admitido.

Ejemplo de solicitud con variables de una colección de Postman:

```json
{
  "usuario": "{{usuario}}",
  "contrasena": "{{claveCaso}}"
}
```

SQLite conserva las cuentas locales. La tabla guarda una sal y una clave derivada mediante scrypt. El caso demuestra verificación de credenciales. Las respuestas de este servicio no emiten una sesión ni un token de acceso.
