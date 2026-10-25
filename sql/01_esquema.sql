-- =============================================================
-- OdontoCita - Script de creación de la base de datos
-- Motor: SQL Server 2022 (Express)
--
-- Crea la base "odontocita" si no existe y vuelve a crear sus 11 tablas.
-- ATENCIÓN: borra los datos de esas tablas. No toca ninguna otra base.
-- Ejecutar en SSMS o con:  sqlcmd -S localhost -E -f 65001 -i 01_esquema.sql
--
-- Decisiones de diseño:
--  * Modelo en 3FN: ningún dato se guarda dos veces (el odontólogo de una
--    atención se obtiene de su cita).
--  * Las reglas que se pueden expresar en una sola fila van en CHECK; las que
--    comparan varias filas (cruces de citas, monto = total) van en la capa de
--    negocio de la aplicación, dentro de una transacción.
--  * Toda clave foránea tiene índice (SQL Server no los crea solo).
--  * Nombres con intercalación CI_AI: al buscar no importan tildes ni mayúsculas
--    ("rios" encuentra "Ríos").
-- =============================================================

IF DB_ID(N'odontocita') IS NULL
    CREATE DATABASE odontocita COLLATE Modern_Spanish_CI_AS;
GO

USE odontocita;
GO

-- Se borran en orden inverso a las dependencias (primero los hijos)
DROP TABLE IF EXISTS pago;
DROP TABLE IF EXISTS detalle_atencion;
DROP TABLE IF EXISTS atencion;
DROP TABLE IF EXISTS tratamiento;
DROP TABLE IF EXISTS cita;
DROP TABLE IF EXISTS paciente;
DROP TABLE IF EXISTS horario_odontologo;
DROP TABLE IF EXISTS odontologo;
DROP TABLE IF EXISTS especialidad;
DROP TABLE IF EXISTS usuario;
DROP TABLE IF EXISTS rol;
GO

-- -------------------------------------------------------------
-- Seguridad
-- -------------------------------------------------------------
CREATE TABLE rol (
    id_rol      INT IDENTITY(1,1) CONSTRAINT pk_rol PRIMARY KEY,
    codigo      NVARCHAR(20)  NOT NULL CONSTRAINT uq_rol_codigo UNIQUE,
    descripcion NVARCHAR(100) NOT NULL,
    CONSTRAINT chk_rol_codigo CHECK (codigo IN (N'ADMIN', N'RECEPCION', N'ODONTOLOGO'))
);

CREATE TABLE usuario (
    id_usuario    INT IDENTITY(1,1) CONSTRAINT pk_usuario PRIMARY KEY,
    username      NVARCHAR(60)  NOT NULL CONSTRAINT uq_usuario_username UNIQUE,
    password_hash NVARCHAR(100) NOT NULL,            -- hash BCrypt, nunca la contraseña
    id_rol        INT           NOT NULL CONSTRAINT fk_usuario_rol REFERENCES rol (id_rol),
    activo        BIT           NOT NULL CONSTRAINT df_usuario_activo DEFAULT 1,
    ultimo_acceso DATETIME2(0)  NULL,
    -- Bloqueo tras varias contraseñas equivocadas seguidas (contra quien prueba claves al azar)
    intentos_fallidos INT       NOT NULL CONSTRAINT df_usuario_intentos DEFAULT 0,
    bloqueado_hasta   DATETIME2(0) NULL,
    CONSTRAINT chk_usuario_username CHECK (LEN(username) >= 4 AND username NOT LIKE N'% %'),
    CONSTRAINT chk_usuario_intentos CHECK (intentos_fallidos >= 0)
);
CREATE INDEX idx_usuario_rol ON usuario (id_rol);

-- -------------------------------------------------------------
-- Odontólogos y horarios
-- -------------------------------------------------------------
CREATE TABLE especialidad (
    id_especialidad INT IDENTITY(1,1) CONSTRAINT pk_especialidad PRIMARY KEY,
    nombre          NVARCHAR(100) COLLATE Modern_Spanish_CI_AI NOT NULL CONSTRAINT uq_especialidad_nombre UNIQUE,
    activo          BIT           NOT NULL CONSTRAINT df_especialidad_activo DEFAULT 1
);

CREATE TABLE odontologo (
    id_odontologo   INT IDENTITY(1,1) CONSTRAINT pk_odontologo PRIMARY KEY,
    nombres         NVARCHAR(80) COLLATE Modern_Spanish_CI_AI NOT NULL,
    apellidos       NVARCHAR(80) COLLATE Modern_Spanish_CI_AI NOT NULL,
    cop             NVARCHAR(20) NOT NULL CONSTRAINT uq_odontologo_cop UNIQUE,  -- colegiatura del Colegio Odontológico del Perú
    id_especialidad INT          NOT NULL CONSTRAINT fk_odontologo_especialidad REFERENCES especialidad (id_especialidad),
    id_usuario      INT          NOT NULL CONSTRAINT uq_odontologo_usuario UNIQUE
                                          CONSTRAINT fk_odontologo_usuario REFERENCES usuario (id_usuario),
    activo          BIT          NOT NULL CONSTRAINT df_odontologo_activo DEFAULT 1
);
CREATE INDEX idx_odontologo_especialidad ON odontologo (id_especialidad);

CREATE TABLE horario_odontologo (
    id_horario    INT IDENTITY(1,1) CONSTRAINT pk_horario PRIMARY KEY,
    id_odontologo INT     NOT NULL CONSTRAINT fk_horario_odontologo REFERENCES odontologo (id_odontologo),
    dia_semana    INT     NOT NULL,  -- 1 = lunes ... 7 = domingo
    hora_inicio   TIME(0) NOT NULL,
    hora_fin      TIME(0) NOT NULL,
    activo        BIT     NOT NULL CONSTRAINT df_horario_activo DEFAULT 1,
    CONSTRAINT chk_horario_dia   CHECK (dia_semana BETWEEN 1 AND 7),
    CONSTRAINT chk_horario_horas CHECK (hora_inicio < hora_fin),
    -- El mismo intervalo no se registra dos veces (los solapes parciales los revisa la aplicación, RN02)
    CONSTRAINT uq_horario_intervalo UNIQUE (id_odontologo, dia_semana, hora_inicio)
);

-- -------------------------------------------------------------
-- Pacientes y citas
-- -------------------------------------------------------------
CREATE TABLE paciente (
    id_paciente      INT IDENTITY(1,1) CONSTRAINT pk_paciente PRIMARY KEY,
    dni              NVARCHAR(8)   NOT NULL CONSTRAINT uq_paciente_dni UNIQUE,
    nombres          NVARCHAR(80)  COLLATE Modern_Spanish_CI_AI NOT NULL,
    apellidos        NVARCHAR(80)  COLLATE Modern_Spanish_CI_AI NOT NULL,
    telefono         NVARCHAR(9)   NULL,
    correo           NVARCHAR(100) NULL,
    fecha_nacimiento DATE          NULL,
    alergias         NVARCHAR(250) NULL,   -- dato clínico que el odontólogo ve antes de atender
    activo           BIT           NOT NULL CONSTRAINT df_paciente_activo DEFAULT 1,
    CONSTRAINT chk_paciente_dni      CHECK (LEN(dni) = 8 AND dni NOT LIKE N'%[^0-9]%'),                 -- exactamente 8 dígitos
    CONSTRAINT chk_paciente_telefono CHECK (telefono IS NULL OR (LEN(telefono) = 9 AND telefono LIKE N'9%'
                                                                 AND telefono NOT LIKE N'%[^0-9]%')),  -- celular de Perú
    CONSTRAINT chk_paciente_correo   CHECK (correo IS NULL OR correo LIKE N'_%@_%._%'),
    CONSTRAINT chk_paciente_nacimiento CHECK (fecha_nacimiento IS NULL
                                              OR fecha_nacimiento BETWEEN '1900-01-01' AND CAST(GETDATE() AS DATE))
);
CREATE INDEX idx_paciente_apellidos ON paciente (apellidos, nombres);  -- búsqueda por nombre

CREATE TABLE cita (
    id_cita            INT IDENTITY(1,1) CONSTRAINT pk_cita PRIMARY KEY,
    id_paciente        INT           NOT NULL CONSTRAINT fk_cita_paciente   REFERENCES paciente (id_paciente),
    id_odontologo      INT           NOT NULL CONSTRAINT fk_cita_odontologo REFERENCES odontologo (id_odontologo),
    fecha              DATE          NOT NULL,
    hora_inicio        TIME(0)       NOT NULL,
    hora_fin           TIME(0)       NOT NULL,
    estado             NVARCHAR(15)  NOT NULL CONSTRAINT df_cita_estado DEFAULT N'PROGRAMADA',
    motivo             NVARCHAR(200) NULL,
    motivo_cancelacion NVARCHAR(200) NULL,   -- por qué se canceló (RF09)
    creado_por         INT           NOT NULL CONSTRAINT fk_cita_usuario REFERENCES usuario (id_usuario),
    creado_en          DATETIME2(0)  NOT NULL CONSTRAINT df_cita_creado_en DEFAULT SYSDATETIME(),
    CONSTRAINT chk_cita_horas  CHECK (hora_inicio < hora_fin),
    CONSTRAINT chk_cita_estado CHECK (estado IN (N'PROGRAMADA', N'ATENDIDA', N'CANCELADA', N'NO_ASISTIO')),
    -- Solo una cita cancelada lleva motivo de cancelación
    CONSTRAINT chk_cita_cancelacion CHECK (motivo_cancelacion IS NULL OR estado = N'CANCELADA')
);
CREATE INDEX idx_cita_odontologo_fecha ON cita (id_odontologo, fecha);  -- agenda de un odontólogo y búsqueda de cruces
CREATE INDEX idx_cita_fecha            ON cita (fecha);                 -- agenda del día de todos los odontólogos
CREATE INDEX idx_cita_paciente         ON cita (id_paciente);           -- historial del paciente
CREATE INDEX idx_cita_creado_por       ON cita (creado_por);

-- -------------------------------------------------------------
-- Atención (MAESTRO) y detalle de atención (DETALLE)
-- -------------------------------------------------------------
CREATE TABLE tratamiento (
    id_tratamiento INT IDENTITY(1,1) CONSTRAINT pk_tratamiento PRIMARY KEY,
    nombre         NVARCHAR(100) COLLATE Modern_Spanish_CI_AI NOT NULL CONSTRAINT uq_tratamiento_nombre UNIQUE,
    descripcion    NVARCHAR(250) NULL,
    precio         DECIMAL(10,2) NOT NULL,
    activo         BIT           NOT NULL CONSTRAINT df_tratamiento_activo DEFAULT 1,
    CONSTRAINT chk_tratamiento_precio CHECK (precio >= 0)
);

-- El odontólogo de la atención es el de su cita: no se repite aquí (3FN)
CREATE TABLE atencion (
    id_atencion   INT IDENTITY(1,1) CONSTRAINT pk_atencion PRIMARY KEY,
    id_cita       INT           NOT NULL CONSTRAINT uq_atencion_cita UNIQUE  -- una cita tiene como máximo una atención
                                         CONSTRAINT fk_atencion_cita REFERENCES cita (id_cita),
    fecha_hora    DATETIME2(0)  NOT NULL CONSTRAINT df_atencion_fecha DEFAULT SYSDATETIME(),
    observaciones NVARCHAR(500) NULL,
    total         DECIMAL(10,2) NOT NULL,
    estado_pago   NVARCHAR(10)  NOT NULL CONSTRAINT df_atencion_estado DEFAULT N'PENDIENTE',
    version       INT           NOT NULL CONSTRAINT df_atencion_version DEFAULT 0,  -- control de concurrencia (@Version)
    CONSTRAINT chk_atencion_total  CHECK (total > 0),   -- al menos un tratamiento con costo (RN07)
    CONSTRAINT chk_atencion_estado CHECK (estado_pago IN (N'PENDIENTE', N'PAGADA'))
);
CREATE INDEX idx_atencion_estado ON atencion (estado_pago);  -- lista de atenciones por cobrar

CREATE TABLE detalle_atencion (
    id_detalle      INT IDENTITY(1,1) CONSTRAINT pk_detalle PRIMARY KEY,
    -- Si se borra una atención pendiente al corregirla, sus detalles se van con ella
    id_atencion     INT           NOT NULL CONSTRAINT fk_detalle_atencion REFERENCES atencion (id_atencion) ON DELETE CASCADE,
    id_tratamiento  INT           NOT NULL CONSTRAINT fk_detalle_tratamiento REFERENCES tratamiento (id_tratamiento),
    cantidad        INT           NOT NULL,
    precio_unitario DECIMAL(10,2) NOT NULL,  -- precio del tratamiento en el momento de la atención (RN06)
    CONSTRAINT uq_detalle_tratamiento UNIQUE (id_atencion, id_tratamiento),
    CONSTRAINT chk_detalle_cantidad CHECK (cantidad BETWEEN 1 AND 32),  -- 32 piezas dentales como tope
    CONSTRAINT chk_detalle_precio   CHECK (precio_unitario >= 0)
);
CREATE INDEX idx_detalle_tratamiento ON detalle_atencion (id_tratamiento);  -- reporte de ingresos por tratamiento

-- -------------------------------------------------------------
-- Pago
-- -------------------------------------------------------------
CREATE TABLE pago (
    id_pago     INT IDENTITY(1,1) CONSTRAINT pk_pago PRIMARY KEY,
    id_atencion INT           NOT NULL CONSTRAINT uq_pago_atencion UNIQUE  -- una atención tiene como máximo un pago
                                       CONSTRAINT fk_pago_atencion REFERENCES atencion (id_atencion),
    monto       DECIMAL(10,2) NOT NULL,
    metodo      NVARCHAR(20)  NOT NULL,
    referencia  NVARCHAR(100) NULL,
    fecha_hora  DATETIME2(0)  NOT NULL CONSTRAINT df_pago_fecha DEFAULT SYSDATETIME(),
    id_usuario  INT           NOT NULL CONSTRAINT fk_pago_usuario REFERENCES usuario (id_usuario),
    CONSTRAINT chk_pago_monto  CHECK (monto > 0),
    CONSTRAINT chk_pago_metodo CHECK (metodo IN (N'EFECTIVO', N'YAPE_PLIN', N'TARJETA')),
    -- Yape/Plin y tarjeta deben tener número de operación
    CONSTRAINT chk_pago_referencia CHECK (metodo = N'EFECTIVO' OR referencia IS NOT NULL)
);
CREATE INDEX idx_pago_fecha   ON pago (fecha_hora);  -- reporte de ingresos del mes
CREATE INDEX idx_pago_usuario ON pago (id_usuario);
GO
