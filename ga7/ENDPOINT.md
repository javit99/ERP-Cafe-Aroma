# API del catálogo de ERP Café Aroma

Base de pruebas `http://127.0.0.1:8080`. La API reutiliza las reglas de producto e inventario de GA7-AA3-EV01 y el acceso administrativo de Spring Security.

| Método y ruta | Datos de entrada | Respuesta |
| --- | --- | --- |
| GET /api/v1/csrf | Sin datos | 200 con `token`, `headerName` y `parameterName` |
| POST /login | Formulario `email`, `password`, `_csrf` | 302 hacia `/productos` al iniciar sesión o `/login?error` si falla |
| GET /api/v1/sesion | Cookie de sesión | 200 con `usuario` |
| POST /logout | Formulario con `_csrf` y cookie de sesión | 302 al acceso. Invalida la sesión |
| GET /api/v1/categorias | Sin parámetros | 200, categorías activas con `id` y `name` |
| GET /api/v1/productos | `q`, `from` y `to` opcionales. Fechas ISO `AAAA-MM-DD` | 200, lista de productos. 400 por filtros inválidos |
| GET /api/v1/productos/{id} | Identificador de producto | 200, producto. 404 si no existe |
| POST /api/v1/productos | Objeto de producto | 201, producto creado y encabezado `Location`. 400 si infringe reglas |
| PUT /api/v1/productos/{id} | Identificador y objeto de producto | 200, producto actualizado. 400 si infringe reglas. 404 si no existe |
| DELETE /api/v1/productos/{id} | Identificador | 204. 400 si tiene existencias o movimientos. 404 si no existe |
| GET /api/v1/inventario | Sin parámetros | 200, existencias y mínimo por producto, con indicador `belowMinimum` |

## Sesión y solicitudes

Obtenga el token en `/api/v1/csrf`, envíe el formulario a `/login` y conserve la cookie `JSESSIONID`. Obtenga un token nuevo después de iniciar sesión. Para POST, PUT y DELETE del catálogo envíe ese token en `X-CSRF-TOKEN`. Las rutas protegidas devuelven 401 para consultas sin sesión y 403 cuando faltan permisos o un token CSRF válido. El controlador devuelve un objeto con `mensaje` en errores de validación.

## Ejemplo de producto

```json
{
  "categoryId": "1",
  "code": "POSTMAN-001",
  "name": "Café de prueba",
  "description": "Prueba del catálogo",
  "unit": "unidad",
  "price": "15000.50",
  "minimumStock": "3",
  "active": true
}
```

Use un identificador activo devuelto por categorías y un código único de hasta 30 caracteres. El precio y el mínimo admiten valores no negativos con hasta dos decimales. El nombre tiene un máximo de 100 caracteres y la descripción un máximo de 255. El producto devuelto también incluye el identificador, la categoría, las existencias y la fecha de actualización. La modificación del producto conserva su stock. La consulta de inventario corresponde al catálogo codificado. Los movimientos de compra y venta requieren sus módulos comerciales.
