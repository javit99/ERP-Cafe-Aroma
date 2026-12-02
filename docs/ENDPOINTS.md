# Rutas de la aplicación

## Servlets y JSP

| Método y ruta | Función |
| --- | --- |
| GET /login | Formulario de ingreso. |
| POST /login | Validar credenciales y abrir sesión. |
| GET /productos | Consultar catálogo; parámetros q, from y to. |
| GET /productos?action=new | Formulario de registro. |
| GET /productos?action=edit&id=ID | Formulario de edición. |
| GET /productos?action=delete&id=ID | Confirmar una posible eliminación sin ejecutarla. |
| POST /productos | action=create, update o delete; parámetros de formulario y csrf. |
| POST /logout | Finalizar sesión. |

Las vistas JSP están bajo WEB-INF y no se abren como archivos públicos. El
servlet carga los datos y utiliza RequestDispatcher. Después de una operación
correcta, redirige al catálogo para evitar repetirla al recargar.

## Spring MVC

| Método y ruta | Función |
| --- | --- |
| GET /login y POST /login | Formulario y autenticación. |
| GET /productos | Catálogo y filtros q, from y to. |
| GET /productos/nuevo | Formulario de registro. |
| POST /productos | Crear un producto. |
| GET /productos/{id}/editar | Formulario de edición. |
| POST /productos/{id} | Guardar la edición. |
| GET /productos/{id}/eliminar | Mostrar confirmación. |
| POST /productos/{id}/eliminar | Ejecutar la eliminación autorizada. |
| POST /logout | Finalizar la sesión. |

Spring Security protege sesión, rol y CSRF. Las vistas usan Thymeleaf. La
persistencia continúa en el DAO JDBC compartido; no se introduce un modelo de
datos diferente para esta versión.
