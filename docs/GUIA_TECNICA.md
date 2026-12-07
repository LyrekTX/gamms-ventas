# Guía técnica de GAMMS

## Arquitectura

La tienda pública se sirve desde `src/main/resources/static/index.html`. Los controladores Spring MVC atienden el panel Thymeleaf y las APIs JSON; los servicios concentran las reglas de ventas e inventario; Spring Data JPA/Hibernate persiste en Microsoft SQL Server.

## Modelo de datos

- `USUARIOS`: credenciales BCrypt, estado y rol del personal.
- `CLIENTES`: datos de comprador y hash de contraseña opcional.
- `PRODUCTOS` y `PRODUCTOS_TALLAS`: catálogo e inventario por talla.
- `VENTAS` y `DETALLES_VENTA`: venta, entrega, método demostrativo, estado y detalle con talla.

Las compras web asocian cliente y venta. El cambio de stock y el registro del pedido se ejecutan en transacción.

## Seguridad

`SecurityConfig` define `SecurityFilterChain`, autenticación de credenciales, permisos por rol y protección CSRF. `GammsUserDetailsService` carga únicamente personal activo desde SQL Server. `AuthInterceptor` conserva comprobaciones de permisos adicionales para las vistas existentes. Los compradores usan sesión del servidor y contraseñas BCrypt; cada cuenta consulta solo sus ventas.

Rutas centrales:

- `POST /api/auth/login`: inicia sesión del personal.
- `POST /api/customer/register` y `/login`: registro e inicio de sesión del comprador.
- `GET /api/customer/me` y `/orders`: perfil y pedidos propios.
- `GET /api/store/catalog`, `POST /api/store/checkout`: catálogo y compra web.

La cookie `XSRF-TOKEN` protege las solicitudes POST de la tienda. Los formularios Thymeleaf reciben el token desde Spring Security.

## Esquema y datos de ejemplo

Ejecuta `scriptBD.sql` en `tienda_gamms`. El archivo es idempotente para los objetos/columnas contemplados, pero revisa las sentencias antes de aplicarlo en producción. Para una demostración usa `usuarios_ejemplo.sql` y luego `datos_ventas_ejemplo.sql`; ambos contienen datos no reales. No uses las credenciales de ejemplo en una publicación.

## Pruebas y CI

`mvnw test` ejecuta cinco pruebas unitarias: tres de permisos de rutas y dos de validación de solicitudes. `DemoApplicationTests.contextLoads` está condicionado a `RUN_SQLSERVER_TESTS=true` porque necesita una instancia SQL Server real. El flujo GitHub Actions ejecuta `mvnw -B test package`; no configura SQL Server ni marca la prueba de integración como aprobada.

## Despliegue

`Dockerfile`, `docker-compose.yml` y `.env.example` permiten construir y arrancar la aplicación como contenedor. SQL Server debe ser un servicio externo alcanzable desde la red del contenedor. Para un despliegue público: crea una base gestionada o alojada con acceso de red restringido, configura `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `GAMMS_ADMIN_USERNAME` y `GAMMS_ADMIN_PASSWORD` en el proveedor, publica la imagen y prueba una compra de extremo a extremo. No hay URL de producción configurada todavía.


