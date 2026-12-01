-- =============================================================
-- OdontoCita - Script de creación de la base de datos
-- Motor: SQL Server 2022 (Express)
--
-- Crea la base "odontocita" si no existe y vuelve a crear sus 14 tablas.
-- ATENCIÓN: borra los datos de esas tablas. No toca ninguna otra base.
-- Ejecutar en SSMS o con:  sqlcmd -S localhost -E -f 65001 -i 01_esquema.sql
--
-- Decisiones de diseño:
--  * Modelo en 3FN: cada dato depende solo de la clave de su tabla (el odontólogo
--    de una atención se obtiene de su cita, no se repite).
--  * Algunos datos se guardan aunque se podrían calcular. Es a propósito, para que
--    las listas y los reportes no los recalculen cada vez:
--      atencion.total         = suma de cantidad x precio_unitario de sus detalles
--      atencion.estado_pago   = PAGADA cuando la atención ya tiene su fila en pago
--      pago.monto             = total de la atención en el momento del cobro
--      plan_tratamiento.total = suma de cantidad x precio_unitario de sus detalles
--                             = suma de sus cuotas
--      plan_tratamiento.estado = PAGADO cuando todas sus cuotas están pagadas
--    La aplicación los escribe en la misma transacción que el dato del que salen,
--    así nunca difieren. Los precio_unitario de los detalles no son un duplicado del
--    catálogo: son el precio que tenía el tratamiento ese día (RN06).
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
DROP TABLE IF EXISTS cuota_plan;
DROP TABLE IF EXISTS detalle_plan;
DROP TABLE IF EXISTS plan_tratamiento;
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
    -- Persona que usa la cuenta (sale en la constancia y en "cancelada por").
    -- En las cuentas de odontólogos queda vacío: su nombre ya está en odontologo y no se repite.
    nombre_completo NVARCHAR(120) COLLATE Modern_Spanish_CI_AI NULL,
    password_hash NVARCHAR(100) NOT NULL,            -- hash BCrypt, nunca la contraseña
    id_rol        INT           NOT NULL CONSTRAINT fk_usuario_rol REFERENCES rol (id_rol),
    activo        BIT           NOT NULL CONSTRAINT df_usuario_activo DEFAULT 1,
    ultimo_acceso DATETIME2(0)  NULL,
    -- Bloqueo tras varias contraseñas equivocadas seguidas (contra quien prueba claves al azar)
    intentos_fallidos INT       NOT NULL CONSTRAINT df_usuario_intentos DEFAULT 0,
    bloqueado_hasta   DATETIME2(0) NULL,
    CONSTRAINT chk_usuario_username CHECK (LEN(username) >= 4 AND username NOT LIKE N'% %'),
    CONSTRAINT chk_usuario_nombre   CHECK (nombre_completo IS NULL OR LEN(nombre_completo) >= 3),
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
    cancelado_por      INT           NULL CONSTRAINT fk_cita_cancelado_por REFERENCES usuario (id_usuario),  -- quién la canceló
    cancelado_en       DATETIME2(0)  NULL,   -- cuándo se canceló
    creado_por         INT           NOT NULL CONSTRAINT fk_cita_usuario REFERENCES usuario (id_usuario),
    creado_en          DATETIME2(0)  NOT NULL CONSTRAINT df_cita_creado_en DEFAULT SYSDATETIME(),
    CONSTRAINT chk_cita_horas  CHECK (hora_inicio < hora_fin),
    CONSTRAINT chk_cita_estado CHECK (estado IN (N'PROGRAMADA', N'ATENDIDA', N'CANCELADA', N'NO_ASISTIO')),
    -- Una cita cancelada lleva su motivo (3 letras o más), quién la canceló y cuándo;
    -- ninguna otra lleva esos tres datos (RF09).
    -- Los IS NOT NULL van escritos: sin ellos, un dato vacío daría "desconocido" y el CHECK lo dejaría pasar.
    CONSTRAINT chk_cita_cancelacion CHECK (
           (estado =  N'CANCELADA' AND motivo_cancelacion IS NOT NULL AND LEN(motivo_cancelacion) >= 3
                                   AND cancelado_por IS NOT NULL AND cancelado_en IS NOT NULL)
        OR (estado <> N'CANCELADA' AND motivo_cancelacion IS NULL
                                   AND cancelado_por IS NULL AND cancelado_en IS NULL))
);
CREATE INDEX idx_cita_odontologo_fecha ON cita (id_odontologo, fecha);  -- agenda de un odontólogo y búsqueda de cruces
CREATE INDEX idx_cita_fecha            ON cita (fecha);                 -- agenda del día de todos los odontólogos
CREATE INDEX idx_cita_paciente_fecha   ON cita (id_paciente, fecha);    -- historial del paciente y cruces entre sus citas
CREATE INDEX idx_cita_creado_por       ON cita (creado_por);
CREATE INDEX idx_cita_cancelado_por    ON cita (cancelado_por);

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

-- -------------------------------------------------------------
-- Plan de tratamiento (MAESTRO) con dos detalles: tratamientos y cuotas
-- El odontólogo presupuesta los tratamientos; recepción cobra las cuotas en orden.
-- Las atenciones hechas dentro del plan quedan CUBIERTAS: no se cobran aparte.
-- -------------------------------------------------------------
CREATE TABLE plan_tratamiento (
    id_plan          INT IDENTITY(1,1) CONSTRAINT pk_plan PRIMARY KEY,
    id_paciente      INT           NOT NULL CONSTRAINT fk_plan_paciente   REFERENCES paciente (id_paciente),
    id_odontologo    INT           NOT NULL CONSTRAINT fk_plan_odontologo REFERENCES odontologo (id_odontologo),
    diagnostico      NVARCHAR(500) NULL,   -- dato clínico: solo lo ve el odontólogo
    creado_en        DATETIME2(0)  NOT NULL CONSTRAINT df_plan_creado_en DEFAULT SYSDATETIME(),
    total            DECIMAL(10,2) NOT NULL,
    numero_cuotas    INT           NOT NULL,
    estado           NVARCHAR(10)  NOT NULL CONSTRAINT df_plan_estado DEFAULT N'VIGENTE',
    motivo_anulacion NVARCHAR(200) NULL,
    anulado_por      INT           NULL CONSTRAINT fk_plan_anulado_por REFERENCES usuario (id_usuario),
    anulado_en       DATETIME2(0)  NULL,
    version          INT           NOT NULL CONSTRAINT df_plan_version DEFAULT 0,  -- control de concurrencia (@Version)
    CONSTRAINT chk_plan_total  CHECK (total > 0),
    CONSTRAINT chk_plan_cuotas CHECK (numero_cuotas BETWEEN 1 AND 24),
    CONSTRAINT chk_plan_estado CHECK (estado IN (N'VIGENTE', N'PAGADO', N'ANULADO')),
    -- Igual que la cita cancelada: un plan anulado lleva motivo, quién y cuándo; ningún otro los lleva
    CONSTRAINT chk_plan_anulacion CHECK (
           (estado =  N'ANULADO' AND motivo_anulacion IS NOT NULL AND LEN(motivo_anulacion) >= 3
                                 AND anulado_por IS NOT NULL AND anulado_en IS NOT NULL)
        OR (estado <> N'ANULADO' AND motivo_anulacion IS NULL AND anulado_por IS NULL AND anulado_en IS NULL))
);
CREATE INDEX idx_plan_paciente    ON plan_tratamiento (id_paciente);
CREATE INDEX idx_plan_odontologo  ON plan_tratamiento (id_odontologo);
CREATE INDEX idx_plan_estado      ON plan_tratamiento (estado);        -- lista de planes con saldo
CREATE INDEX idx_plan_anulado_por ON plan_tratamiento (anulado_por);

CREATE TABLE detalle_plan (
    id_detalle_plan INT IDENTITY(1,1) CONSTRAINT pk_detalle_plan PRIMARY KEY,
    id_plan         INT           NOT NULL CONSTRAINT fk_detalle_plan_plan REFERENCES plan_tratamiento (id_plan) ON DELETE CASCADE,
    id_tratamiento  INT           NOT NULL CONSTRAINT fk_detalle_plan_tratamiento REFERENCES tratamiento (id_tratamiento),
    cantidad        INT           NOT NULL,   -- cuántas veces se hará (las atenciones del plan no pueden pasarla)
    precio_unitario DECIMAL(10,2) NOT NULL,   -- precio del día en que se armó el plan (RN06)
    CONSTRAINT uq_detalle_plan_tratamiento UNIQUE (id_plan, id_tratamiento),
    CONSTRAINT chk_detalle_plan_cantidad CHECK (cantidad BETWEEN 1 AND 32),
    CONSTRAINT chk_detalle_plan_precio   CHECK (precio_unitario >= 0)
);
CREATE INDEX idx_detalle_plan_tratamiento ON detalle_plan (id_tratamiento);

CREATE TABLE cuota_plan (
    id_cuota    INT IDENTITY(1,1) CONSTRAINT pk_cuota PRIMARY KEY,
    id_plan     INT           NOT NULL CONSTRAINT fk_cuota_plan REFERENCES plan_tratamiento (id_plan) ON DELETE CASCADE,
    numero      INT           NOT NULL,   -- 1, 2, 3...: se cobran en ese orden
    vence       DATE          NOT NULL,
    monto       DECIMAL(10,2) NOT NULL,
    -- Datos del cobro: vacíos mientras la cuota no se pague
    pagada_en   DATETIME2(0)  NULL,
    metodo      NVARCHAR(20)  NULL,
    referencia  NVARCHAR(100) NULL,
    cobrado_por INT           NULL CONSTRAINT fk_cuota_cobrado_por REFERENCES usuario (id_usuario),
    CONSTRAINT uq_cuota_numero  UNIQUE (id_plan, numero),
    CONSTRAINT chk_cuota_numero CHECK (numero BETWEEN 1 AND 24),
    CONSTRAINT chk_cuota_monto  CHECK (monto > 0),
    CONSTRAINT chk_cuota_metodo CHECK (metodo IS NULL OR metodo IN (N'EFECTIVO', N'YAPE_PLIN', N'TARJETA')),
    -- Una cuota está sin pagar (todo vacío) o pagada (fecha, medio y quién cobró; Yape/Plin y tarjeta con n.º de operación)
    CONSTRAINT chk_cuota_pago CHECK (
           (pagada_en IS NULL AND metodo IS NULL AND referencia IS NULL AND cobrado_por IS NULL)
        OR (pagada_en IS NOT NULL AND metodo IS NOT NULL AND cobrado_por IS NOT NULL
            AND (metodo = N'EFECTIVO' OR referencia IS NOT NULL)))
);
CREATE INDEX idx_cuota_pagada_en   ON cuota_plan (pagada_en);   -- ingresos del mes
CREATE INDEX idx_cuota_cobrado_por ON cuota_plan (cobrado_por);

-- El odontólogo de la atención es el de su cita: no se repite aquí (3FN)
CREATE TABLE atencion (
    id_atencion   INT IDENTITY(1,1) CONSTRAINT pk_atencion PRIMARY KEY,
    id_cita       INT           NOT NULL CONSTRAINT uq_atencion_cita UNIQUE  -- una cita tiene como máximo una atención
                                         CONSTRAINT fk_atencion_cita REFERENCES cita (id_cita),
    fecha_hora    DATETIME2(0)  NOT NULL CONSTRAINT df_atencion_fecha DEFAULT SYSDATETIME(),
    observaciones NVARCHAR(500) NULL,
    total         DECIMAL(10,2) NOT NULL,
    estado_pago   NVARCHAR(10)  NOT NULL CONSTRAINT df_atencion_estado DEFAULT N'PENDIENTE',
    -- Plan que cubre esta atención (vacío si se cobra aparte)
    id_plan       INT           NULL CONSTRAINT fk_atencion_plan REFERENCES plan_tratamiento (id_plan),
    version       INT           NOT NULL CONSTRAINT df_atencion_version DEFAULT 0,  -- control de concurrencia (@Version)
    CONSTRAINT chk_atencion_total  CHECK (total > 0),   -- al menos un tratamiento con costo (RN07)
    CONSTRAINT chk_atencion_estado CHECK (estado_pago IN (N'PENDIENTE', N'PAGADA', N'CUBIERTA')),
    -- CUBIERTA si y solo si pertenece a un plan: la paga el plan en cuotas, no se cobra dos veces
    CONSTRAINT chk_atencion_plan CHECK ((id_plan IS NULL AND estado_pago <> N'CUBIERTA')
                                     OR (id_plan IS NOT NULL AND estado_pago = N'CUBIERTA'))
);
CREATE INDEX idx_atencion_estado ON atencion (estado_pago);  -- lista de atenciones por cobrar
CREATE INDEX idx_atencion_plan   ON atencion (id_plan);      -- avance del plan

CREATE TABLE detalle_atencion (
    id_detalle      INT IDENTITY(1,1) CONSTRAINT pk_detalle PRIMARY KEY,
    -- La aplicación nunca borra una atención (al corregirla cambia sus detalles en el sitio).
    -- El CASCADE es solo para que no puedan quedar detalles sin su atención.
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
