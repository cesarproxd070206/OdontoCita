-- =============================================================
-- OdontoCita - PA1
-- Datos de prueba (TODOS FICTICIOS: nombres, DNI, colegiaturas y precios)
-- Ejecutar después de 01_odontocita_schema.sql
-- =============================================================

USE odontocita_db;
SET NAMES utf8mb4;

DELIMITER //
BEGIN NOT ATOMIC
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;

    START TRANSACTION;
    IF EXISTS (SELECT 1 FROM rol)
       OR EXISTS (SELECT 1 FROM usuario)
       OR EXISTS (SELECT 1 FROM especialidad)
       OR EXISTS (SELECT 1 FROM odontologo)
       OR EXISTS (SELECT 1 FROM horario_odontologo)
       OR EXISTS (SELECT 1 FROM paciente)
       OR EXISTS (SELECT 1 FROM cita)
       OR EXISTS (SELECT 1 FROM tratamiento)
       OR EXISTS (SELECT 1 FROM atencion)
       OR EXISTS (SELECT 1 FROM detalle_atencion)
       OR EXISTS (SELECT 1 FROM pago) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Los datos de prueba requieren las 11 tablas vacias';
    END IF;

INSERT INTO rol (id_rol, codigo, descripcion) VALUES
    (1, 'ADMIN',      'Administrador'),
    (2, 'RECEPCION',  'Recepcionista'),
    (3, 'ODONTOLOGO', 'Odontólogo');

-- En el PA1 todavía no hay inicio de sesión: estas cuentas no tienen contraseña válida.
INSERT INTO usuario (id_usuario, username, password_hash, id_rol) VALUES
    (1, 'admin',      'SIN_ACCESO_PA1', 1),
    (2, 'recepcion',  'SIN_ACCESO_PA1', 2),
    (3, 'dra.torres', 'SIN_ACCESO_PA1', 3),
    (4, 'dr.salazar', 'SIN_ACCESO_PA1', 3);

INSERT INTO especialidad (id_especialidad, nombre) VALUES
    (1, 'Odontología general'),
    (2, 'Ortodoncia');

INSERT INTO odontologo (id_odontologo, nombres, apellidos, cop, id_especialidad, id_usuario) VALUES
    (1, 'Andrea', 'Torres Vílchez',  'COP-00001', 1, 3),
    (2, 'Martín', 'Salazar Chávez',  'COP-00002', 2, 4);

-- La Dra. Torres atiende de lunes a sábado en la mañana; el Dr. Salazar, lunes a viernes en la tarde
INSERT INTO horario_odontologo (id_odontologo, dia_semana, hora_inicio, hora_fin) VALUES
    (1, 1, '08:00', '13:00'), (1, 2, '08:00', '13:00'), (1, 3, '08:00', '13:00'),
    (1, 4, '08:00', '13:00'), (1, 5, '08:00', '13:00'), (1, 6, '08:00', '12:00'),
    (2, 1, '15:00', '20:00'), (2, 2, '15:00', '20:00'), (2, 3, '15:00', '20:00'),
    (2, 4, '15:00', '20:00'), (2, 5, '15:00', '20:00');

INSERT INTO paciente (id_paciente, dni, nombres, apellidos, telefono, fecha_nacimiento) VALUES
    (1, '70000001', 'Lucía',    'Paredes Quispe',  '900000001', '1998-04-12'),
    (2, '70000002', 'Carlos',   'Mendoza Ruiz',    '900000002', '1985-11-03'),
    (3, '70000003', 'María',    'Castillo Flores', '900000003', '2004-07-21'),
    (4, '70000004', 'Jorge',    'Vásquez Díaz',    NULL,        '1972-01-30'),
    (5, '70000005', 'Valeria',  'Rojas Sánchez',   '900000005', NULL),
    (6, '70000006', 'Fernando', 'Guevara León',    '900000006', '1990-09-15');

INSERT INTO tratamiento (id_tratamiento, nombre, descripcion, precio) VALUES
    (1, 'Consulta y evaluación',   'Revisión general y diagnóstico',          40.00),
    (2, 'Profilaxis (limpieza)',   'Limpieza dental con ultrasonido',         80.00),
    (3, 'Resina simple',           'Curación de caries en una pieza',        120.00),
    (4, 'Radiografía periapical',  'Radiografía de una pieza dental',         25.00),
    (5, 'Extracción simple',       'Extracción de pieza sin complicaciones', 100.00),
    (6, 'Aplicación de flúor',     'Prevención de caries',                    35.00);

-- Citas PROGRAMADAS relativas al día en que se ejecuta el script,
-- para que siempre haya citas disponibles en la demostración.
INSERT INTO cita (id_paciente, id_odontologo, fecha, hora_inicio, hora_fin, motivo, creado_por) VALUES
    (1, 1, CURDATE(),                           '08:00', '08:30', 'Dolor en muela inferior',   2),
    (2, 1, CURDATE(),                           '09:00', '09:30', 'Limpieza semestral',        2),
    (3, 2, CURDATE(),                           '15:00', '15:30', 'Control de brackets',       2),
    (4, 1, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '10:00', '10:30', 'Evaluación general',        2),
    (5, 2, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '16:00', '16:30', 'Sensibilidad dental',       2),
    (6, 1, DATE_ADD(CURDATE(), INTERVAL 2 DAY), '11:00', '11:30', 'Extracción programada',     2);

    COMMIT;
END//
DELIMITER ;
