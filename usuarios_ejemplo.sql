/*
  Usuarios de demostración para GAMMS.
  Ejecutar después de scriptBD.sql en SQL Server.
  Clave temporal compartida: GAMMS2026!
  Cambia estas credenciales antes de usar datos reales.
*/
USE [tienda_gamms];
GO

DECLARE @password_hash varchar(255) = '$2a$10$5oh5ny7xaLilQBLSo2jfN.cHzHleikADnveZ3Ku9N2UAaijqC4s.S';

INSERT INTO dbo.USUARIOS (usuario, password_hash, rol, estado, fecha_creacion)
SELECT ejemplos.usuario, @password_hash, ejemplos.rol, 1, SYSDATETIME()
FROM (VALUES
    ('propietario.demo', 'PROPIETARIO'),
    ('admin.demo', 'ADMINISTRADOR'),
    ('gerente.demo', 'GERENTE'),
    ('empleado.demo', 'PERSONAL')
) AS ejemplos(usuario, rol)
WHERE NOT EXISTS (
    SELECT 1 FROM dbo.USUARIOS existentes WHERE existentes.usuario = ejemplos.usuario
);
GO

SELECT usuario, rol, estado
FROM dbo.USUARIOS
WHERE usuario IN ('propietario.demo','admin.demo','gerente.demo','empleado.demo')
ORDER BY rol;
GO
