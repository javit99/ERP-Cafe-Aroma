# GA7-220501096-AA5-EV01 · Registro e inicio de sesión

Abra PowerShell en esta carpeta y ejecute `node server.mjs` con Node.js 24. La API escucha en `http://127.0.0.1:8091`. No requiere instalar bibliotecas npm. El programa crea `datos/cuentas.sqlite` en el primer arranque.

El archivo ENDPOINT.md describe entradas y respuestas. Importe `postman/coleccion.postman_collection.json` para probar registro, acceso, credenciales incorrectas, duplicado, formato inválido y usuario inexistente. La colección genera una cuenta distinta para cada ejecución. Deje la terminal del servidor abierta mientras hace las solicitudes.
