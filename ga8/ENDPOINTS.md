# Servicios de integración

Las rutas se sirven en `/api/v1`. El inicio de sesión utiliza `POST /login` con campos de formulario `email`, `password` y el token devuelto por `GET /api/v1/csrf`. Las peticiones de escritura REST usan la sesión, el encabezado CSRF devuelto y JSON. El cierre usa `POST /logout`.

| Ruta | Método | Acceso y comportamiento |
| --- | --- | --- |
| `/sesion`, `/inicio` | GET | Cuentas autorizadas. Identidad y rol, o indicadores y actividad de inventario. |
| `/categorias`, `/productos`, `/productos/{id}` | GET | Administrador. Lee categorías y catálogo. |
| `/productos`, `/productos/{id}` | POST, PUT, DELETE | Administrador. Escribe siguiendo el contrato del catálogo GA7. |
| `/inventario`, `/inventario/movimientos` | GET | Administrador y Empleado. Saldos y movimientos recientes. |
| `/inventario/ajustes` | POST | Administrador. `productId`, `quantity` con signo y `note`. Devuelve saldo. |
| `/ventas`, `/ventas/opciones` | GET | Administrador y Empleado. Listado y opciones válidas para venta. |
| `/ventas` | POST | Administrador y Empleado. `invoice`, `customerId` opcional, `productId`, `quantity`, `payment`. Devuelve comprobante y saldo. |
| `/compras`, `/compras/opciones` | GET | Administrador. Listado y opciones válidas para compra. |
| `/compras` | POST | Administrador. `invoice`, `supplierId`, `productId`, `quantity`, `cost`. Devuelve comprobante y saldo. |
| `/clientes`, `/proveedores` | GET, POST | Administrador. Consulta o registra un contacto. |
| `/clientes/{id}`, `/proveedores/{id}` | PUT | Administrador. Actualiza documento, nombre, contacto, teléfono, correo, dirección y estado. |
| `/usuarios` | GET, POST | Administrador. Lista o crea cuentas. El alta recibe `firstName`, `lastName`, `document`, `birthDate`, `email`, `password` y `role`. |
| `/reportes?desde=AAAA-MM-DD&hasta=AAAA-MM-DD` | GET | Administrador. Totales del período, ventas por producto y alertas actuales. |

Los registros exitosos devuelven 201. El inventario insuficiente y los campos inválidos devuelven 400. Los conflictos de unicidad en las operaciones nuevas devuelven 409. Sin una sesión válida se recibe 401. Una operación sin permisos o sin token CSRF válido se rechaza con 403.
