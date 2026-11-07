ALTER TABLE paciente
    ADD COLUMN id_usuario INT NULL,
    ADD CONSTRAINT uq_paciente_usuario UNIQUE (id_usuario),
    ADD CONSTRAINT fk_paciente_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario);

CREATE TABLE invitacion_paciente (
    id_invitacion BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_paciente INT NOT NULL,
    id_emisor INT NOT NULL,
    token_hash BINARY(32) NOT NULL,
    creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    vence_en DATETIME(6) NOT NULL,
    consumido_en DATETIME(6) NULL,
    revocado_en DATETIME(6) NULL,
    CONSTRAINT uq_invitacion_paciente_token UNIQUE (token_hash),
    CONSTRAINT fk_invitacion_paciente_ficha FOREIGN KEY (id_paciente) REFERENCES paciente (id_paciente),
    CONSTRAINT fk_invitacion_paciente_emisor FOREIGN KEY (id_emisor) REFERENCES usuario (id_usuario),
    CONSTRAINT chk_invitacion_paciente_vigencia CHECK (vence_en > creado_en),
    CONSTRAINT chk_invitacion_paciente_cierre CHECK (
        (consumido_en IS NULL OR consumido_en >= creado_en)
        AND (revocado_en IS NULL OR revocado_en >= creado_en)
        AND (consumido_en IS NULL OR revocado_en IS NULL)
    )
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

INSERT INTO rol (codigo, descripcion)
SELECT 'PACIENTE', 'Paciente del consultorio'
WHERE NOT EXISTS (SELECT 1 FROM rol WHERE codigo = 'PACIENTE');
