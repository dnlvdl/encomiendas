-- =====================================================================
-- AutenticacionDB: estructura del microservicio autenticacion-ms (puerto 8083)
-- Crea la base, las tablas y carga roles y permisos de ejemplo.
-- Nota: trabajadorId es un ID de TrabajadorDB, por eso no tiene clave foránea.
-- =====================================================================
IF DB_ID(N'AutenticacionDB') IS NULL
    CREATE DATABASE AutenticacionDB;
GO

USE AutenticacionDB;
GO

CREATE TABLE permiso (
    id           BIGINT IDENTITY(1,1) PRIMARY KEY,
    codigo       VARCHAR(60)   NOT NULL UNIQUE,
    descripcion  NVARCHAR(200) NULL
);

CREATE TABLE rol (
    id      BIGINT IDENTITY(1,1) PRIMARY KEY,
    nombre  VARCHAR(60) NOT NULL UNIQUE
);

CREATE TABLE rol_permiso (
    rolId      BIGINT NOT NULL,
    permisoId  BIGINT NOT NULL,
    CONSTRAINT pk_rol_permiso PRIMARY KEY (rolId, permisoId),
    CONSTRAINT fk_rol_permiso_rol FOREIGN KEY (rolId) REFERENCES rol(id),
    CONSTRAINT fk_rol_permiso_permiso FOREIGN KEY (permisoId) REFERENCES permiso(id)
);

CREATE TABLE usuario (
    id            BIGINT IDENTITY(1,1) PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    passwordHash  VARCHAR(100) NOT NULL,
    trabajadorId  BIGINT       NOT NULL,
    activo        BIT          NOT NULL,
    creadoEn      DATETIME2    NOT NULL DEFAULT SYSDATETIME(),
    ultimoAcceso  DATETIME2    NULL
);

CREATE TABLE usuario_rol (
    usuarioId  BIGINT NOT NULL,
    rolId      BIGINT NOT NULL,
    CONSTRAINT pk_usuario_rol PRIMARY KEY (usuarioId, rolId),
    CONSTRAINT fk_usuario_rol_usuario FOREIGN KEY (usuarioId) REFERENCES usuario(id) ON DELETE CASCADE,
    CONSTRAINT fk_usuario_rol_rol FOREIGN KEY (rolId) REFERENCES rol(id)
);
GO

-- ---------- Datos maestros ----------
INSERT INTO permiso (codigo, descripcion) VALUES
    ('PEDIDOS_CONSULTAR',      N'Consultar pedidos y su seguimiento'),
    ('PEDIDOS_GESTIONAR',      N'Crear, modificar y eliminar pedidos'),
    ('LOGISTICA_GESTIONAR',    N'Administrar vehículos, rutas y asignaciones'),
    ('TRABAJADORES_GESTIONAR', N'Administrar trabajadores'),
    ('USUARIOS_GESTIONAR',     N'Administrar usuarios y roles');

INSERT INTO rol (nombre) VALUES
    ('ADMINISTRADOR_LOGISTICA'),
    ('OPERADOR_SUCURSAL'),
    ('CONDUCTOR');

-- ADMINISTRADOR_LOGISTICA: todos los permisos
INSERT INTO rol_permiso (rolId, permisoId)
SELECT r.id, p.id FROM rol r CROSS JOIN permiso p WHERE r.nombre = 'ADMINISTRADOR_LOGISTICA';

-- OPERADOR_SUCURSAL: pedidos
INSERT INTO rol_permiso (rolId, permisoId)
SELECT r.id, p.id FROM rol r JOIN permiso p ON p.codigo IN ('PEDIDOS_CONSULTAR', 'PEDIDOS_GESTIONAR')
WHERE r.nombre = 'OPERADOR_SUCURSAL';

-- CONDUCTOR: solo consulta
INSERT INTO rol_permiso (rolId, permisoId)
SELECT r.id, p.id FROM rol r JOIN permiso p ON p.codigo = 'PEDIDOS_CONSULTAR'
WHERE r.nombre = 'CONDUCTOR';
GO
