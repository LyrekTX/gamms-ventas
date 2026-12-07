Warning: truncated output (original token count: 1014)
Total output lines: 75

# GAMMS — Proyecto final

Aplicación web para la tienda ficticia GAMMS, desarrollada como caso académico. La tienda pública permite consultar prendas sin iniciar sesión; **Mi cuenta** reúne el acceso y registro de compradores y el inicio de sesión del personal.

## Funciones

- Catálogo público, detalle por prenda, vistas, disponibilidad por talla S/M/L/XL, favoritos y carrito con cantidades.
- Cuenta de comprador persistida en SQL Server, historial propio de pedidos y cierre de sesión.
- Checkout para delivery o recojo; los pedidos se guardan como ventas con cliente, teléfono, dirección y referencia cuando corresponde, artículos/tallas, método de pago, envío y estado.
- Panel interno con ventas, clientes, productos, inventario por talla y reportes, con permisos por rol.
- Interfaz adaptable a escritorio, tablet y celular.

Tarjeta y Yape son opciones de demostración: no se procesan cobros ni se almacenan datos de tarjeta. No existe verificación de correo ni integración con courier.

## Tecnologías

- Java 21, Spring Boot y Maven.
- Spring MVC, Thymeleaf, Spring Data JPA/Hibernate y Microsoft SQL Server.
- Spring Security para autenticación y autorización del personal; BCrypt para contraseñas; validación Jakarta para solicitudes.
- HTML, CSS y JavaScript para la tienda pública.

## Requisitos y configuración

Necesitas JDK 21 y SQL Server. Crea/actualiza la base `tienda_gamms` ejecutando `scriptBD.sql`; si usas la estructura anterior de APF3, este script añade las tablas y columnas de la versión final. No uses el script de muestra en una base con datos importantes sin revisar primero el contenido.

Define estas variables antes de iniciar:

| Variable | Descripción |
| --- | --- |
| `DB_URL` | URL JDBC de SQL Server. |
| `DB_USERNAME` | Usuario de la base de datos. |
| `DB_PASSWORD` | Contraseña de SQL Server. |
| `GAMMS_ADMIN_USERNAME` | Usuario propietario inicial opcional. |
| `GAMMS_ADMIN_PASSWORD` | Contraseña para crear el propiet…14 tokens truncated…` valida el esquema; no crea ni migra tablas automáticamente.

### Ejecutar en Windows PowerShell

```powershell
$env:DB_URL = "jdbc:sqlserver://localhost:1433;databaseName=tienda_gamms;encrypt=true;trustServerCertificate=true"
$env:DB_USERNAME = "sa"
$env:DB_PASSWORD = "CAMBIA_ESTA_CLAVE"
$env:GAMMS_ADMIN_USERNAME = "propietario"
$env:GAMMS_ADMIN_PASSWORD = "CAMBIA_ESTA_CLAVE"
.\mvnw.cmd spring-boot:run
```

Abre `http://localhost:8080/`. En **Mi cuenta**, crea la cuenta de comprador o selecciona el acceso del equipo. Si necesitas datos de ejemplo, ejecuta `usuarios_ejemplo.sql` y luego `datos_ventas_ejemplo.sql` después del esquema. Las contraseñas incluidas en el script de usuarios son únicamente para demostración.

### Ejecutar con Docker

Copia `.env.example` a `.env`, coloca credenciales propias y ejecuta:

```powershell
docker compose up --build -d
```

El contenedor ejecuta la aplicación. SQL Server debe estar accesible en el `DB_URL` configurado desde el contenedor. No subas `.env` al repositorio.

## Seguridad y roles

Spring Security autentica al personal con las cuentas de `USUARIOS`; los permisos se restringen por rol y ruta. Las contraseñas usan BCrypt y las solicitudes de modificación usan protección CSRF. El personal inicia sesión desde **Mi cuenta**; la página de tienda permanece pública.

## Pruebas

Ejecuta `.\mvnw.cmd test` para las pruebas unitarias de validación y autenticación. La prueba de carga completa que requiere SQL Server es opcional: define `RUN_SQLSERVER_TESTS=true` con la base preparada para ejecutarla. GitHub Actions ejecuta las pruebas que no requieren SQL Server y empaqueta la aplicación.

## Documentación adicional

- [Guía de uso](docs/GUIA_USUARIO.md)
- [Guía técnica y de despliegue](docs/GUIA_TECNICA.md)

La configuración de contenedor y CI está incluida, pero la aplicación no está publicada en una nube. Para hacerlo se requiere una cuenta de hosting y una base SQL Server accesible desde ese entorno.

