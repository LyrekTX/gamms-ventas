/*
  GAMMS - Script de base de datos para la entrega final
  Compatible con Spring Boot / Spring Data JPA / SQL Server.
  Puede ejecutarse más de una vez: crea lo que falta y adapta el esquema APF3
  existente sin borrar productos, clientes, usuarios ni ventas.
*/
USE [master];
GO
IF DB_ID(N'tienda_gamms') IS NULL
    CREATE DATABASE [tienda_gamms];
GO
USE [tienda_gamms];
GO
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO

/* Tablas base: los nombres y tipos coinciden con las entidades Java. */
IF OBJECT_ID(N'dbo.CLIENTES', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.CLIENTES (
        id_cliente int IDENTITY(1,1) NOT NULL CONSTRAINT PK_CLIENTES PRIMARY KEY,
        nombre varchar(100) NOT NULL,
        documento_identidad varchar(20) NULL,
        telefono varchar(15) NULL,
        email varchar(100) NULL,
        password_hash varchar(100) NULL,
        direccion varchar(200) NULL,
        fecha_registro datetime2(0) NOT NULL CONSTRAINT DF_CLIENTES_fecha_registro DEFAULT (SYSDATETIME())
    );
END;
GO

/* Las cuentas públicas de compradores usan contraseñas BCrypt; NULL conserva las fichas de caja sin cuenta. */
IF COL_LENGTH(N'dbo.CLIENTES', N'password_hash') IS NULL
    ALTER TABLE dbo.CLIENTES ADD password_hash varchar(100) NULL;
GO

IF OBJECT_ID(N'dbo.PRODUCTOS', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.PRODUCTOS (
        id_producto int IDENTITY(1,1) NOT NULL CONSTRAINT PK_PRODUCTOS PRIMARY KEY,
        nombre varchar(100) NOT NULL,
        descripcion varchar(500) NULL,
        precio decimal(10,2) NOT NULL,
        stock int NOT NULL CONSTRAINT DF_PRODUCTOS_stock DEFAULT (0),
        estado bit NOT NULL CONSTRAINT DF_PRODUCTOS_estado DEFAULT (1),
        fecha_creacion datetime2(0) NOT NULL CONSTRAINT DF_PRODUCTOS_fecha_creacion DEFAULT (SYSDATETIME()),
        fecha_actualizacion datetime2(0) NULL,
        CONSTRAINT CK_PRODUCTOS_precio CHECK (precio >= 0),
        CONSTRAINT CK_PRODUCTOS_stock CHECK (stock >= 0)
    );
END;
GO

IF OBJECT_ID(N'dbo.USUARIOS', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.USUARIOS (
        id_usuario int IDENTITY(1,1) NOT NULL CONSTRAINT PK_USUARIOS PRIMARY KEY,
        usuario varchar(50) NOT NULL,
        password_hash varchar(255) NOT NULL,
        rol varchar(20) NOT NULL,
        estado bit NOT NULL CONSTRAINT DF_USUARIOS_estado DEFAULT (1),
        fecha_creacion datetime2(0) NOT NULL CONSTRAINT DF_USUARIOS_fecha_creacion DEFAULT (SYSDATETIME()),
        ultima_conexion datetime2(0) NULL,
        CONSTRAINT UQ_USUARIOS_usuario UNIQUE (usuario)
    );
END;
GO

IF OBJECT_ID(N'dbo.VENTAS', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.VENTAS (
        id_venta int IDENTITY(1,1) NOT NULL CONSTRAINT PK_VENTAS PRIMARY KEY,
        id_usuario int NOT NULL,
        id_cliente int NULL,
        fecha_venta datetime2(0) NOT NULL CONSTRAINT DF_VENTAS_fecha_venta DEFAULT (SYSDATETIME()),
        subtotal decimal(10,2) NOT NULL CONSTRAINT DF_VENTAS_subtotal DEFAULT (0),
        impuesto decimal(10,2) NOT NULL CONSTRAINT DF_VENTAS_impuesto DEFAULT (0),
        total decimal(10,2) NOT NULL CONSTRAINT DF_VENTAS_total DEFAULT (0),
        estado varchar(20) NOT NULL CONSTRAINT DF_VENTAS_estado DEFAULT ('REGISTRADA')
    );
END;
GO

/* Datos operativos de pedidos web; columnas NULL mantienen compatibilidad con ventas de caja/APF3. */
IF COL_LENGTH(N'dbo.VENTAS', N'referencia_web') IS NULL ALTER TABLE dbo.VENTAS ADD referencia_web varchar(36) NULL;
IF COL_LENGTH(N'dbo.VENTAS', N'tipo_entrega') IS NULL ALTER TABLE dbo.VENTAS ADD tipo_entrega varchar(12) NULL;
IF COL_LENGTH(N'dbo.VENTAS', N'direccion_entrega') IS NULL ALTER TABLE dbo.VENTAS ADD direccion_entrega varchar(200) NULL;
IF COL_LENGTH(N'dbo.VENTAS', N'distrito_entrega') IS NULL ALTER TABLE dbo.VENTAS ADD distrito_entrega varchar(100) NULL;
IF COL_LENGTH(N'dbo.VENTAS', N'referencia_entrega') IS NULL ALTER TABLE dbo.VENTAS ADD referencia_entrega varchar(160) NULL;
IF COL_LENGTH(N'dbo.VENTAS', N'telefono_contacto') IS NULL ALTER TABLE dbo.VENTAS ADD telefono_contacto varchar(20) NULL;
IF COL_LENGTH(N'dbo.VENTAS', N'metodo_pago') IS NULL ALTER TABLE dbo.VENTAS ADD metodo_pago varchar(20) NULL;
IF COL_LENGTH(N'dbo.VENTAS', N'costo_envio') IS NULL ALTER TABLE dbo.VENTAS ADD costo_envio decimal(10,2) NOT NULL CONSTRAINT DF_VENTAS_costo_envio DEFAULT (0);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.VENTAS') AND name=N'UX_VENTAS_referencia_web')
    CREATE UNIQUE INDEX UX_VENTAS_referencia_web ON dbo.VENTAS(referencia_web) WHERE referencia_web IS NOT NULL;
GO

IF OBJECT_ID(N'dbo.DETALLES_VENTA', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.DETALLES_VENTA (
        id_detalle int IDENTITY(1,1) NOT NULL CONSTRAINT PK_DETALLES_VENTA PRIMARY KEY,
        id_venta int NOT NULL,
        id_producto int NOT NULL,
        cantidad int NOT NULL,
        precio_unitario decimal(10,2) NOT NULL,
        subtotal decimal(10,2) NOT NULL,
        talla varchar(2) NULL,
        CONSTRAINT CK_DETALLES_VENTA_cantidad CHECK (cantidad > 0)
    );
END;
GO

/* APF3 llamaba a esta columna contraseña_hash; JPA usa password_hash. */
IF OBJECT_ID(N'dbo.USUARIOS', N'U') IS NOT NULL
   AND COL_LENGTH(N'dbo.USUARIOS', N'password_hash') IS NULL
   AND COL_LENGTH(N'dbo.USUARIOS', N'contraseña_hash') IS NOT NULL
BEGIN
    EXEC sys.sp_rename N'dbo.USUARIOS.contraseña_hash', N'password_hash', N'COLUMN';
END;
GO

/* Completa valores anteriores antes de endurecer las restricciones JPA. */
IF OBJECT_ID(N'dbo.PRODUCTOS', N'U') IS NOT NULL
BEGIN
    UPDATE dbo.PRODUCTOS SET estado = 1 WHERE estado IS NULL;
    UPDATE dbo.PRODUCTOS SET stock = 0 WHERE stock IS NULL;
    ALTER TABLE dbo.PRODUCTOS ALTER COLUMN estado bit NOT NULL;
    ALTER TABLE dbo.PRODUCTOS ALTER COLUMN stock int NOT NULL;
END;
GO
IF OBJECT_ID(N'dbo.USUARIOS', N'U') IS NOT NULL
BEGIN
    UPDATE dbo.USUARIOS SET estado = 1 WHERE estado IS NULL;
    ALTER TABLE dbo.USUARIOS ALTER COLUMN estado bit NOT NULL;
END;
GO
IF OBJECT_ID(N'dbo.VENTAS', N'U') IS NOT NULL
BEGIN
    UPDATE dbo.VENTAS SET fecha_venta = SYSDATETIME() WHERE fecha_venta IS NULL;
    UPDATE dbo.VENTAS SET subtotal = 0 WHERE subtotal IS NULL;
    UPDATE dbo.VENTAS SET impuesto = 0 WHERE impuesto IS NULL;
    UPDATE dbo.VENTAS SET total = 0 WHERE total IS NULL;
    UPDATE dbo.VENTAS SET estado = 'REGISTRADA' WHERE estado IS NULL;
    ALTER TABLE dbo.VENTAS ALTER COLUMN fecha_venta datetime2(0) NOT NULL;
    ALTER TABLE dbo.VENTAS ALTER COLUMN estado varchar(20) NOT NULL;
END;
GO

IF OBJECT_ID(N'dbo.PRODUCTOS', N'U') IS NOT NULL
BEGIN
    UPDATE dbo.PRODUCTOS SET fecha_creacion = SYSDATETIME() WHERE fecha_creacion IS NULL;
    ALTER TABLE dbo.PRODUCTOS ALTER COLUMN fecha_creacion datetime2(0) NOT NULL;
    ALTER TABLE dbo.PRODUCTOS ALTER COLUMN fecha_actualizacion datetime2(0) NULL;
END;
GO
IF OBJECT_ID(N'dbo.CLIENTES', N'U') IS NOT NULL
BEGIN
    UPDATE dbo.CLIENTES SET fecha_registro = SYSDATETIME() WHERE fecha_registro IS NULL;
    ALTER TABLE dbo.CLIENTES ALTER COLUMN fecha_registro datetime2(0) NOT NULL;
END;
GO
IF OBJECT_ID(N'dbo.USUARIOS', N'U') IS NOT NULL
BEGIN
    UPDATE dbo.USUARIOS SET fecha_creacion = SYSDATETIME() WHERE fecha_creacion IS NULL;
    ALTER TABLE dbo.USUARIOS ALTER COLUMN fecha_creacion datetime2(0) NOT NULL;
    ALTER TABLE dbo.USUARIOS ALTER COLUMN ultima_conexion datetime2(0) NULL;
END;
GO
/* Sustituye las restricciones APF3 que impedían usar los roles y estados finales. */
DECLARE @constraint_name sysname, @ddl nvarchar(max);
DECLARE role_constraints CURSOR LOCAL FAST_FORWARD FOR
    SELECT name FROM sys.check_constraints
    WHERE parent_object_id = OBJECT_ID(N'dbo.USUARIOS')
      AND definition LIKE N'%rol%';
OPEN role_constraints;
FETCH NEXT FROM role_constraints INTO @constraint_name;
WHILE @@FETCH_STATUS = 0
BEGIN
    SET @ddl = N'ALTER TABLE dbo.USUARIOS DROP CONSTRAINT ' + QUOTENAME(@constraint_name) + N';';
    EXEC sys.sp_executesql @ddl;
    FETCH NEXT FROM role_constraints INTO @constraint_name;
END;
CLOSE role_constraints;
DEALLOCATE role_constraints;
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = N'CK_USUARIOS_rol')
    ALTER TABLE dbo.USUARIOS ADD CONSTRAINT CK_USUARIOS_rol
    CHECK (rol IN ('PROPIETARIO','ADMINISTRADOR','GERENTE','PERSONAL','VENDEDOR'));
GO

DECLARE @sale_constraint_name sysname, @sale_ddl nvarchar(max);
DECLARE sale_constraints CURSOR LOCAL FAST_FORWARD FOR
    SELECT name FROM sys.check_constraints
    WHERE parent_object_id = OBJECT_ID(N'dbo.VENTAS')
      AND definition LIKE N'%estado%';
OPEN sale_constraints;
FETCH NEXT FROM sale_constraints INTO @sale_constraint_name;
WHILE @@FETCH_STATUS = 0
BEGIN
    SET @sale_ddl = N'ALTER TABLE dbo.VENTAS DROP CONSTRAINT ' + QUOTENAME(@sale_constraint_name) + N';';
    EXEC sys.sp_executesql @sale_ddl;
    FETCH NEXT FROM sale_constraints INTO @sale_constraint_name;
END;
CLOSE sale_constraints;
DEALLOCATE sale_constraints;
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = N'CK_VENTAS_estado')
    ALTER TABLE dbo.VENTAS ADD CONSTRAINT CK_VENTAS_estado
    CHECK (estado IN ('REGISTRADA','PENDIENTE','PREPARANDO','ENVIADO','COMPLETADA','CANCELADA'));
GO

/* Catálogo que aparece en la tienda. Solo crea los nombres faltantes. */
INSERT INTO dbo.PRODUCTOS (nombre, descripcion, precio, stock, estado)
SELECT v.nombre, N'Prenda de colección GAMMS.', v.precio, 20, 1
FROM (VALUES
 (N'Vestido floral ligero',119.90),(N'Blusa de lino',79.90),(N'Short de algodón',59.90),(N'Falda midi plisada',89.90),(N'Chaqueta denim',149.90),(N'Camiseta estampada',49.90),(N'Suéter tejido',99.90),(N'Pantalón sastre',119.90),(N'Falda de pana',84.90),(N'Abrigo largo de lana',269.90),(N'Cárdigan grueso',139.90),(N'Chaqueta acolchada',189.90),
 (N'Camiseta básica',39.90),(N'Short de baño',69.90),(N'Polo piqué',64.90),(N'Pantalón chino',109.90),(N'Pantalón baggy denim',189.90),(N'Chaqueta bomber',159.90),(N'Camisa oxford',89.90),(N'Suéter cuello redondo',99.90),(N'Jean slim',119.90),(N'Abrigo de paño',279.90),(N'Chaqueta puffer',199.90),(N'Suéter de lana',129.90),
 (N'Camiseta dinosaurios',34.90),(N'Short deportivo',39.90),(N'Vestido de rayas',69.90),(N'Jogger de algodón',59.90),(N'Chaqueta cortaviento',79.90),(N'Suéter con cuello',64.90),(N'Falda de tul',54.90),(N'Abrigo con capucha',129.90),(N'Chaqueta polar',99.90)
) AS v(nombre, precio)
WHERE NOT EXISTS (SELECT 1 FROM dbo.PRODUCTOS p WHERE p.nombre=v.nombre);
GO
/* Tallas estándar y stock independiente por talla para el catálogo GAMMS. */
IF OBJECT_ID(N'dbo.PRODUCTOS_TALLAS', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.PRODUCTOS_TALLAS (
        id_producto_talla int IDENTITY(1,1) NOT NULL CONSTRAINT PK_PRODUCTOS_TALLAS PRIMARY KEY,
        id_producto int NOT NULL,
        talla varchar(2) NOT NULL,
        stock int NOT NULL CONSTRAINT DF_PRODUCTOS_TALLAS_stock DEFAULT (0),
        fecha_actualizacion datetime2(0) NOT NULL CONSTRAINT DF_PRODUCTOS_TALLAS_fecha DEFAULT (SYSDATETIME()),
        CONSTRAINT UQ_PRODUCTOS_TALLAS_producto_talla UNIQUE (id_producto, talla),
        CONSTRAINT CK_PRODUCTOS_TALLAS_talla CHECK (talla IN ('S','M','L','XL')),
        CONSTRAINT CK_PRODUCTOS_TALLAS_stock CHECK (stock >= 0),
        CONSTRAINT FK_PRODUCTOS_TALLAS_PRODUCTOS FOREIGN KEY (id_producto)
            REFERENCES dbo.PRODUCTOS(id_producto) ON DELETE CASCADE
    );
END;
GO

/* Si un producto antiguo aún no tiene tallas, reparte su stock total entre S/M/L/XL. */
INSERT INTO dbo.PRODUCTOS_TALLAS (id_producto, talla, stock)
SELECT p.id_producto, t.talla, t.stock
FROM dbo.PRODUCTOS AS p
CROSS APPLY (VALUES
    ('S', p.stock / 4),
    ('M', p.stock / 4),
    ('L', p.stock / 4),
    ('XL', p.stock - (3 * (p.stock / 4)))
) AS t(talla, stock)
WHERE NOT EXISTS (
    SELECT 1 FROM dbo.PRODUCTOS_TALLAS AS pt WHERE pt.id_producto = p.id_producto
);
GO

/* Las ventas nuevas pueden guardar la talla; las ventas de APF3 conservan NULL. */
IF COL_LENGTH(N'dbo.DETALLES_VENTA', N'talla') IS NULL
    ALTER TABLE dbo.DETALLES_VENTA ADD talla varchar(2) NULL;
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = N'CK_DETALLES_VENTA_talla')
    ALTER TABLE dbo.DETALLES_VENTA ADD CONSTRAINT CK_DETALLES_VENTA_talla
    CHECK (talla IS NULL OR talla IN ('S','M','L','XL'));
GO

/* Relaciones, agregadas solo si todavía no existen. */
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK_VENTAS_USUARIOS')
    ALTER TABLE dbo.VENTAS ADD CONSTRAINT FK_VENTAS_USUARIOS
    FOREIGN KEY (id_usuario) REFERENCES dbo.USUARIOS(id_usuario);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK_VENTAS_CLIENTES')
    ALTER TABLE dbo.VENTAS ADD CONSTRAINT FK_VENTAS_CLIENTES
    FOREIGN KEY (id_cliente) REFERENCES dbo.CLIENTES(id_cliente);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK_DETALLES_VENTA_VENTAS')
    ALTER TABLE dbo.DETALLES_VENTA ADD CONSTRAINT FK_DETALLES_VENTA_VENTAS
    FOREIGN KEY (id_venta) REFERENCES dbo.VENTAS(id_venta) ON DELETE CASCADE;
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK_DETALLES_VENTA_PRODUCTOS')
    ALTER TABLE dbo.DETALLES_VENTA ADD CONSTRAINT FK_DETALLES_VENTA_PRODUCTOS
    FOREIGN KEY (id_producto) REFERENCES dbo.PRODUCTOS(id_producto);
GO

/* Índices usados por búsqueda y reportes. */
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.PRODUCTOS') AND name = N'UX_PRODUCTOS_nombre')
    CREATE UNIQUE INDEX UX_PRODUCTOS_nombre ON dbo.PRODUCTOS(nombre);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.CLIENTES') AND name = N'IX_CLIENTES_email')
    CREATE INDEX IX_CLIENTES_email ON dbo.CLIENTES(email) WHERE email IS NOT NULL;
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.USUARIOS') AND name = N'UX_USUARIOS_usuario')
    CREATE UNIQUE INDEX UX_USUARIOS_usuario ON dbo.USUARIOS(usuario);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.VENTAS') AND name = N'IX_VENTAS_fecha_venta')
    CREATE INDEX IX_VENTAS_fecha_venta ON dbo.VENTAS(fecha_venta);
GO

/* No se inserta una contraseña predeterminada. El propietario inicial se crea
   desde GAMMS_ADMIN_USERNAME y GAMMS_ADMIN_PASSWORD al arrancar Spring Boot. */
SELECT N'Esquema GAMMS actualizado correctamente.' AS resultado;
GO
