/*
  Datos de demostración para poblar el dashboard con clientes y ventas recientes.
  Requiere ejecutar primero scriptBD.sql y usuarios_ejemplo.sql.
  Es repetible: registra cada venta de muestra una sola vez usando su código interno.
  También descuenta el inventario de la talla vendida.
*/
USE [tienda_gamms];
GO
SET XACT_ABORT ON;
GO

IF OBJECT_ID(N'dbo.GAMMS_DEMO_VENTAS', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.GAMMS_DEMO_VENTAS (
        codigo varchar(40) NOT NULL CONSTRAINT PK_GAMMS_DEMO_VENTAS PRIMARY KEY,
        id_venta int NOT NULL,
        fecha_creacion datetime2(0) NOT NULL CONSTRAINT DF_GAMMS_DEMO_VENTAS_fecha DEFAULT (SYSDATETIME()),
        CONSTRAINT FK_GAMMS_DEMO_VENTAS_VENTAS FOREIGN KEY (id_venta)
            REFERENCES dbo.VENTAS(id_venta)
    );
END;
GO

BEGIN TRY
    BEGIN TRANSACTION;

    INSERT INTO dbo.CLIENTES (nombre, documento_identidad, telefono, email, direccion, fecha_registro)
    SELECT v.nombre, v.documento, v.telefono, v.email, v.direccion, SYSDATETIME()
    FROM (VALUES
        ('Valeria Rojas', 'DEMO-1001', '987654321', 'valeria.demo@gamms.test', 'Chiclayo'),
        ('Diego Salazar', 'DEMO-1002', '986543217', 'diego.demo@gamms.test', 'La Victoria, Chiclayo'),
        ('Camila Torres', 'DEMO-1003', '985432176', 'camila.demo@gamms.test', 'José Leonardo Ortiz')
    ) AS v(nombre, documento, telefono, email, direccion)
    WHERE NOT EXISTS (
        SELECT 1 FROM dbo.CLIENTES c WHERE c.documento_identidad = v.documento
    );

    DECLARE @usuarioId int;
    SELECT @usuarioId = id_usuario FROM dbo.USUARIOS WHERE usuario = 'admin.demo' AND estado = 1;
    IF @usuarioId IS NULL
        THROW 51001, 'No existe admin.demo. Ejecuta primero usuarios_ejemplo.sql.', 1;

    DECLARE @muestras TABLE (
        codigo varchar(40) NOT NULL,
        documento varchar(20) NOT NULL,
        producto varchar(100) NOT NULL,
        talla varchar(2) NOT NULL,
        cantidad int NOT NULL,
        diasAtras int NOT NULL
    );
    INSERT INTO @muestras (codigo, documento, producto, talla, cantidad, diasAtras) VALUES
        ('DEMO-VENTA-001', 'DEMO-1001', 'Short deportivo', 'M', 2, 0),
        ('DEMO-VENTA-002', 'DEMO-1002', 'Vestido de rayas', 'L', 1, 1),
        ('DEMO-VENTA-003', 'DEMO-1003', 'Pantalón baggy denim', 'L', 1, 3),
        ('DEMO-VENTA-004', 'DEMO-1001', 'Abrigo largo de lana', 'XL', 1, 6);

    DECLARE @codigo varchar(40), @documento varchar(20), @productoNombre varchar(100),
            @talla varchar(2), @cantidad int, @diasAtras int;
    DECLARE @clienteId int, @productoId int, @precio decimal(10,2), @idVenta int, @subtotal decimal(10,2);
    DECLARE muestras_cursor CURSOR LOCAL FAST_FORWARD FOR
        SELECT codigo, documento, producto, talla, cantidad, diasAtras FROM @muestras;
    OPEN muestras_cursor;
    FETCH NEXT FROM muestras_cursor INTO @codigo, @documento, @productoNombre, @talla, @cantidad, @diasAtras;
    WHILE @@FETCH_STATUS = 0
    BEGIN
        IF NOT EXISTS (SELECT 1 FROM dbo.GAMMS_DEMO_VENTAS WITH (UPDLOCK, HOLDLOCK) WHERE codigo = @codigo)
        BEGIN
            SELECT @clienteId = id_cliente FROM dbo.CLIENTES WHERE documento_identidad = @documento;
            SELECT @productoId = id_producto, @precio = precio FROM dbo.PRODUCTOS WHERE nombre = @productoNombre AND estado = 1;
            IF @clienteId IS NULL THROW 51002, 'Falta un cliente de demostración.', 1;
            IF @productoId IS NULL THROW 51003, 'Falta un producto de demostración; ejecuta scriptBD.sql.', 1;

            UPDATE dbo.PRODUCTOS_TALLAS WITH (UPDLOCK, ROWLOCK)
                SET stock = stock - @cantidad, fecha_actualizacion = SYSDATETIME()
                WHERE id_producto = @productoId AND talla = @talla AND stock >= @cantidad;
            IF @@ROWCOUNT <> 1 THROW 51004, 'No hay stock suficiente en una talla para los ejemplos.', 1;

            UPDATE dbo.PRODUCTOS
                SET stock = (SELECT COALESCE(SUM(stock), 0) FROM dbo.PRODUCTOS_TALLAS WHERE id_producto = @productoId),
                    fecha_actualizacion = SYSDATETIME()
                WHERE id_producto = @productoId;

            SET @subtotal = @precio * @cantidad;
            INSERT INTO dbo.VENTAS (id_usuario, id_cliente, fecha_venta, subtotal, impuesto, total, estado)
            VALUES (@usuarioId, @clienteId,
                    DATEADD(HOUR, 12, CONVERT(datetime2(0), DATEADD(DAY, -@diasAtras, CONVERT(date, SYSDATETIME())))),
                    @subtotal, 0, @subtotal, 'COMPLETADA');
            SET @idVenta = CONVERT(int, SCOPE_IDENTITY());
            INSERT INTO dbo.DETALLES_VENTA (id_venta, id_producto, cantidad, precio_unitario, subtotal, talla)
            VALUES (@idVenta, @productoId, @cantidad, @precio, @subtotal, @talla);
            INSERT INTO dbo.GAMMS_DEMO_VENTAS (codigo, id_venta) VALUES (@codigo, @idVenta);
        END;
        FETCH NEXT FROM muestras_cursor INTO @codigo, @documento, @productoNombre, @talla, @cantidad, @diasAtras;
    END;
    CLOSE muestras_cursor;
    DEALLOCATE muestras_cursor;

    COMMIT TRANSACTION;
END TRY
BEGIN CATCH
    IF CURSOR_STATUS('local', 'muestras_cursor') >= 0 CLOSE muestras_cursor;
    IF CURSOR_STATUS('local', 'muestras_cursor') > -3 DEALLOCATE muestras_cursor;
    IF XACT_STATE() <> 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
GO

SELECT COUNT(*) AS clientes_demo
FROM dbo.CLIENTES
WHERE documento_identidad IN ('DEMO-1001','DEMO-1002','DEMO-1003');
SELECT COUNT(*) AS ventas_demo
FROM dbo.GAMMS_DEMO_VENTAS;
GO
