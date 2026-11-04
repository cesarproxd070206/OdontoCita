-- Esquema PA1 para una base odontocita_db existente y vacía.
USE odontocita_db;
SET NAMES utf8mb4;

DELIMITER //
BEGIN NOT ATOMIC
    IF EXISTS (SELECT 1 FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE()) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'odontocita_db debe estar vacia antes de crear el esquema';
    END IF;

CREATE TABLE rol (
    id_rol      INT AUTO_INCREMENT PRIMARY KEY,
    codigo      VARCHAR(20)  NOT NULL UNIQUE,
    descripcion VARCHAR(100) NOT NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE usuario (
    id_usuario    INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(60)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    id_rol        INT          NOT NULL,
    activo        BOOLEAN      NOT NULL DEFAULT TRUE,
    ultimo_acceso DATETIME     NULL,
    CONSTRAINT fk_usuario_rol FOREIGN KEY (id_rol) REFERENCES rol (id_rol)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- -------------------------------------------------------------
-- Odontólogos y horarios
-- -------------------------------------------------------------
CREATE TABLE especialidad (
    id_especialidad INT AUTO_INCREMENT PRIMARY KEY,
    nombre          VARCHAR(100) NOT NULL UNIQUE,
    activo          BOOLEAN      NOT NULL DEFAULT TRUE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE odontologo (
    id_odontologo   INT AUTO_INCREMENT PRIMARY KEY,
    nombres         VARCHAR(80) NOT NULL,
    apellidos       VARCHAR(80) NOT NULL,
    cop             VARCHAR(20) NOT NULL UNIQUE,  -- colegiatura del Colegio Odontológico del Perú
    id_especialidad INT         NOT NULL,
    id_usuario      INT         NOT NULL UNIQUE,
    activo          BOOLEAN     NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_odontologo_especialidad FOREIGN KEY (id_especialidad) REFERENCES especialidad (id_especialidad),
    CONSTRAINT fk_odontologo_usuario      FOREIGN KEY (id_usuario)      REFERENCES usuario (id_usuario)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE horario_odontologo (
    id_horario    INT AUTO_INCREMENT PRIMARY KEY,
    id_odontologo INT     NOT NULL,
    dia_semana    TINYINT NOT NULL,  -- 1 = lunes ... 7 = domingo
    hora_inicio   TIME    NOT NULL,
    hora_fin      TIME    NOT NULL,
    activo        BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_horario_dia   CHECK (dia_semana BETWEEN 1 AND 7),
    CONSTRAINT chk_horario_horas CHECK (hora_inicio < hora_fin),
    CONSTRAINT fk_horario_odontologo FOREIGN KEY (id_odontologo) REFERENCES odontologo (id_odontologo)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- -------------------------------------------------------------
-- Pacientes y citas
-- -------------------------------------------------------------
CREATE TABLE paciente (
    id_paciente      INT AUTO_INCREMENT PRIMARY KEY,
    dni              CHAR(8)     NOT NULL UNIQUE,
    nombres          VARCHAR(80) NOT NULL,
    apellidos        VARCHAR(80) NOT NULL,
    telefono         VARCHAR(20) NULL,
    fecha_nacimiento DATE        NULL,
    activo           BOOLEAN     NOT NULL DEFAULT TRUE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE cita (
    id_cita       INT AUTO_INCREMENT PRIMARY KEY,
    id_paciente   INT          NOT NULL,
    id_odontologo INT          NOT NULL,
    fecha         DATE         NOT NULL,
    hora_inicio   TIME         NOT NULL,
    hora_fin      TIME         NOT NULL,
    estado        VARCHAR(15)  NOT NULL DEFAULT 'PROGRAMADA',
    motivo        VARCHAR(200) NULL,
    creado_por    INT          NOT NULL,
    creado_en     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_cita_horas  CHECK (hora_inicio < hora_fin),
    CONSTRAINT chk_cita_estado CHECK (estado IN ('PROGRAMADA', 'ATENDIDA', 'CANCELADA', 'NO_ASISTIO')),
    CONSTRAINT fk_cita_paciente   FOREIGN KEY (id_paciente)   REFERENCES paciente (id_paciente),
    CONSTRAINT fk_cita_odontologo FOREIGN KEY (id_odontologo) REFERENCES odontologo (id_odontologo),
    CONSTRAINT fk_cita_usuario    FOREIGN KEY (creado_por)    REFERENCES usuario (id_usuario)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Índice para buscar la agenda de un odontólogo por fecha
CREATE INDEX idx_cita_odontologo_fecha ON cita (id_odontologo, fecha);

-- -------------------------------------------------------------
-- Atención (MAESTRO) y detalle de atención (DETALLE)
-- -------------------------------------------------------------
CREATE TABLE tratamiento (
    id_tratamiento INT AUTO_INCREMENT PRIMARY KEY,
    nombre         VARCHAR(100)  NOT NULL UNIQUE,
    descripcion    VARCHAR(250)  NULL,
    precio         DECIMAL(10,2) NOT NULL,
    activo         BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_tratamiento_precio CHECK (precio >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE atencion (
    id_atencion   INT AUTO_INCREMENT PRIMARY KEY,
    id_cita       INT           NOT NULL UNIQUE,  -- una cita tiene como máximo una atención
    id_odontologo INT           NOT NULL,
    fecha_hora    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    observaciones VARCHAR(500)  NULL,
    total         DECIMAL(10,2) NOT NULL,
    estado_pago   VARCHAR(10)   NOT NULL DEFAULT 'PENDIENTE',
    CONSTRAINT chk_atencion_total  CHECK (total >= 0),
    CONSTRAINT chk_atencion_estado CHECK (estado_pago IN ('PENDIENTE', 'PAGADA')),
    CONSTRAINT fk_atencion_cita       FOREIGN KEY (id_cita)       REFERENCES cita (id_cita),
    CONSTRAINT fk_atencion_odontologo FOREIGN KEY (id_odontologo) REFERENCES odontologo (id_odontologo)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE detalle_atencion (
    id_detalle      INT AUTO_INCREMENT PRIMARY KEY,
    id_atencion     INT           NOT NULL,
    id_tratamiento  INT           NOT NULL,
    cantidad        INT           NOT NULL,
    precio_unitario DECIMAL(10,2) NOT NULL,  -- precio del tratamiento en el momento de la atención
    CONSTRAINT uq_detalle_tratamiento UNIQUE (id_atencion, id_tratamiento),
    CONSTRAINT chk_detalle_cantidad CHECK (cantidad > 0),
    CONSTRAINT chk_detalle_precio   CHECK (precio_unitario >= 0),
    CONSTRAINT fk_detalle_atencion    FOREIGN KEY (id_atencion)    REFERENCES atencion (id_atencion),
    CONSTRAINT fk_detalle_tratamiento FOREIGN KEY (id_tratamiento) REFERENCES tratamiento (id_tratamiento)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- -------------------------------------------------------------
-- Pago (se usa en el producto final)
-- -------------------------------------------------------------
CREATE TABLE pago (
    id_pago     INT AUTO_INCREMENT PRIMARY KEY,
    id_atencion INT           NOT NULL UNIQUE,  -- una atención tiene como máximo un pago
    monto       DECIMAL(10,2) NOT NULL,
    metodo      VARCHAR(20)   NOT NULL,
    referencia  VARCHAR(100)  NULL,
    fecha_hora  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_usuario  INT           NOT NULL,
    CONSTRAINT chk_pago_monto  CHECK (monto > 0),
    CONSTRAINT chk_pago_metodo CHECK (metodo IN ('EFECTIVO', 'YAPE_PLIN', 'TARJETA')),
    CONSTRAINT fk_pago_atencion FOREIGN KEY (id_atencion) REFERENCES atencion (id_atencion),
    CONSTRAINT fk_pago_usuario  FOREIGN KEY (id_usuario)  REFERENCES usuario (id_usuario)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
END//
DELIMITER ;
