-- =============================================================
-- OdontoCita - Datos de prueba (todos ficticios)
-- Ejecutar DESPUÉS de 01_esquema.sql:  sqlcmd -S localhost -E -i 02_datos_prueba.sql
--
-- Usuarios de demostración (contraseña de todos: Demo2026)
--   admin       -> Administrador
--   recepcion   -> Recepción
--   dra.rojas, dr.vega, dra.campos -> Odontólogos
--
-- Las citas se calculan desde la fecha en que se ejecuta el script,
-- así la demo siempre tiene citas de ayer, de hoy y de mañana.
-- =============================================================

USE odontocita;
GO
SET NOCOUNT ON;
SET DATEFIRST 1;  -- 1 = lunes ... 7 = domingo (igual que horario_odontologo.dia_semana)

-- -------------------------------------------------------------
-- Roles y usuarios
-- -------------------------------------------------------------
INSERT INTO rol (codigo, descripcion) VALUES
    (N'ADMIN',      N'Administrador del sistema'),
    (N'RECEPCION',  N'Recepción: pacientes, agenda y cobros'),
    (N'ODONTOLOGO', N'Odontólogo: su agenda y sus atenciones');

-- Hash BCrypt de "Demo2026"
DECLARE @hash NVARCHAR(100) = N'$2a$10$uwJCRyHAH.N6vj/MQ0naTeGEN7TvbWZsYKHsVK5P/uG/IOmP8gKyG';

-- El nombre de los odontólogos va en su ficha (tabla odontologo), por eso aquí queda en NULL
INSERT INTO usuario (username, nombre_completo, password_hash, id_rol) VALUES
    (N'admin',      N'Jorge Salazar Quiroz', @hash, (SELECT id_rol FROM rol WHERE codigo = N'ADMIN')),
    (N'recepcion',  N'Milagros Torres Peña', @hash, (SELECT id_rol FROM rol WHERE codigo = N'RECEPCION')),
    (N'dra.rojas',  NULL,                    @hash, (SELECT id_rol FROM rol WHERE codigo = N'ODONTOLOGO')),
    (N'dr.vega',    NULL,                    @hash, (SELECT id_rol FROM rol WHERE codigo = N'ODONTOLOGO')),
    (N'dra.campos', NULL,                    @hash, (SELECT id_rol FROM rol WHERE codigo = N'ODONTOLOGO'));

-- -------------------------------------------------------------
-- Especialidades, odontólogos y horarios
-- -------------------------------------------------------------
INSERT INTO especialidad (nombre) VALUES
    (N'Odontología general'),
    (N'Ortodoncia'),
    (N'Endodoncia');

INSERT INTO odontologo (nombres, apellidos, cop, id_especialidad, id_usuario) VALUES
    (N'Lucía',   N'Rojas Paredes', N'COP-21458',
        (SELECT id_especialidad FROM especialidad WHERE nombre = N'Odontología general'),
        (SELECT id_usuario FROM usuario WHERE username = N'dra.rojas')),
    (N'Martín',  N'Vega Salazar',  N'COP-18733',
        (SELECT id_especialidad FROM especialidad WHERE nombre = N'Ortodoncia'),
        (SELECT id_usuario FROM usuario WHERE username = N'dr.vega')),
    (N'Andrea',  N'Campos Ruiz',   N'COP-25091',
        (SELECT id_especialidad FROM especialidad WHERE nombre = N'Endodoncia'),
        (SELECT id_usuario FROM usuario WHERE username = N'dra.campos'));

DECLARE @rojas  INT = (SELECT id_odontologo FROM odontologo WHERE cop = N'COP-21458');
DECLARE @vega   INT = (SELECT id_odontologo FROM odontologo WHERE cop = N'COP-18733');
DECLARE @campos INT = (SELECT id_odontologo FROM odontologo WHERE cop = N'COP-25091');

-- Rojas: lunes a sábado de mañana y lunes a viernes de tarde
INSERT INTO horario_odontologo (id_odontologo, dia_semana, hora_inicio, hora_fin)
SELECT @rojas, d.dia, '08:00', '13:00' FROM (VALUES (1),(2),(3),(4),(5),(6)) d(dia)
UNION ALL
SELECT @rojas, d.dia, '15:00', '19:00' FROM (VALUES (1),(2),(3),(4),(5)) d(dia);

-- Vega: lunes a sábado de 9 a 14
INSERT INTO horario_odontologo (id_odontologo, dia_semana, hora_inicio, hora_fin)
SELECT @vega, d.dia, '09:00', '14:00' FROM (VALUES (1),(2),(3),(4),(5),(6)) d(dia);

-- Campos: lunes a viernes de 14 a 20 y sábado de 14 a 18
INSERT INTO horario_odontologo (id_odontologo, dia_semana, hora_inicio, hora_fin)
SELECT @campos, d.dia, '14:00', '20:00' FROM (VALUES (1),(2),(3),(4),(5)) d(dia)
UNION ALL
SELECT @campos, 6, '14:00', '18:00';

-- -------------------------------------------------------------
-- Tratamientos (precios en soles)
-- -------------------------------------------------------------
INSERT INTO tratamiento (nombre, descripcion, precio) VALUES
    (N'Consulta y diagnóstico',     N'Evaluación inicial y plan de tratamiento',          50.00),
    (N'Profilaxis',                 N'Limpieza dental con ultrasonido',                   80.00),
    (N'Resina simple',              N'Restauración de una cara',                         120.00),
    (N'Resina compuesta',           N'Restauración de dos o más caras',                  180.00),
    (N'Extracción simple',          N'Extracción de pieza sin cirugía',                  100.00),
    (N'Radiografía periapical',     N'Radiografía de una pieza',                          35.00),
    (N'Endodoncia unirradicular',   N'Tratamiento de conducto de una raíz',              350.00),
    (N'Blanqueamiento',             N'Blanqueamiento en consultorio',                    450.00),
    (N'Control de ortodoncia',      N'Ajuste mensual de brackets',                       150.00),
    (N'Aplicación de flúor',        N'Barniz de flúor',                                   40.00);

-- -------------------------------------------------------------
-- Pacientes (25, para que se note la paginación)
-- -------------------------------------------------------------
INSERT INTO paciente (dni, nombres, apellidos, telefono, fecha_nacimiento) VALUES
    (N'45128763', N'Carlos',    N'Mendoza Ríos',      N'987654321', '1990-03-14'),
    (N'47236981', N'María',     N'Quispe Huamán',     N'976543210', '1985-07-22'),
    (N'72459813', N'José',      N'Fernández Castillo',N'965432109', '2001-11-05'),
    (N'41983276', N'Rosa',      N'Chávez Delgado',    N'954321098', '1978-01-30'),
    (N'70315984', N'Luis',      N'Torres Vásquez',    N'943210987', '1999-09-18'),
    (N'46872315', N'Ana',       N'Ramírez Silva',     N'932109876', '1992-04-02'),
    (N'73641259', N'Jorge',     N'Gutiérrez Flores',  N'921098765', '2003-06-27'),
    (N'42597138', N'Carmen',    N'Díaz Montenegro',   N'910987654', '1981-12-11'),
    (N'71825346', N'Pedro',     N'Sánchez Bravo',     N'998877665', '1997-02-08'),
    (N'48136725', N'Lucía',     N'Herrera Campos',    N'987766554', '1988-08-19'),
    (N'74592618', N'Diego',     N'Castro Zapata',     N'976655443', '2005-05-25'),
    (N'43718254', N'Elena',     N'Morales Guerrero',  N'965544332', '1975-10-03'),
    (N'70984352', N'Miguel',    N'Vargas Peña',       N'954433221', '2000-01-16'),
    (N'45291837', N'Patricia',  N'Rojas Alarcón',     N'943322110', '1993-03-29'),
    (N'72168945', N'Fernando',  N'Cruz Lozano',       N'932211009', '1996-07-07'),
    (N'47859213', N'Sofía',     N'Medina Saavedra',   N'921100998', '1987-11-21'),
    (N'73425196', N'Ricardo',   N'Ortiz Cabrera',     N'910099887', '2002-09-12'),
    (N'41632879', N'Gabriela',  N'Paredes León',      N'999888777', '1979-04-15'),
    (N'71293546', N'Andrés',    N'Romero Tello',      N'988777666', '1998-12-01'),
    (N'46518732', N'Valeria',   N'Espinoza Mori',     N'977666555', '1991-06-10'),
    (N'74826153', N'Daniel',    N'Aguilar Ruiz',      N'966555444', '2004-02-24'),
    (N'42375918', N'Isabel',    N'Navarro Cárdenas',  N'955444333', '1983-08-06'),
    (N'70653824', N'Sebastián', N'Reyes Ponce',       N'944333222', '2001-10-28'),
    (N'48912367', N'Natalia',   N'Salazar Vera',      N'933222111', '1989-05-17'),
    (N'72581439', N'Héctor',    N'Benites Soto',      N'922111000', '1994-01-09');

-- Algunos pacientes con correo y alergias (el odontólogo las ve antes de atender)
UPDATE paciente SET correo = N'carlos.mendoza@correo.pe', alergias = N'Penicilina' WHERE dni = N'45128763';
UPDATE paciente SET correo = N'maria.quispe@correo.pe'                             WHERE dni = N'47236981';
UPDATE paciente SET alergias = N'Látex'                                            WHERE dni = N'46872315';
UPDATE paciente SET correo = N'diego.castro@correo.pe', alergias = N'Lidocaína'    WHERE dni = N'74592618';

-- -------------------------------------------------------------
-- Citas: ayer (cerradas), hoy y mañana (programadas)
-- -------------------------------------------------------------
DECLARE @hoy DATE = CAST(SYSDATETIME() AS DATE);
IF DATEPART(WEEKDAY, @hoy) = 7 SET @hoy = DATEADD(DAY, 1, @hoy);          -- domingo: se usa el lunes
DECLARE @ayer DATE = DATEADD(DAY, -1, @hoy);
IF DATEPART(WEEKDAY, @ayer) = 7 SET @ayer = DATEADD(DAY, -2, @hoy);       -- si ayer fue domingo, el sábado
DECLARE @manana DATE = DATEADD(DAY, 1, @hoy);
IF DATEPART(WEEKDAY, @manana) = 7 SET @manana = DATEADD(DAY, 2, @hoy);   -- si mañana es domingo, el lunes

DECLARE @recep INT = (SELECT id_usuario FROM usuario WHERE username = N'recepcion');

-- Atajo para el id de un paciente por su DNI
DECLARE @p TABLE (dni NVARCHAR(8) PRIMARY KEY, id INT);
INSERT INTO @p SELECT dni, id_paciente FROM paciente;

-- Ayer
INSERT INTO cita (id_paciente, id_odontologo, fecha, hora_inicio, hora_fin, estado, motivo, creado_por) VALUES
    ((SELECT id FROM @p WHERE dni = N'45128763'), @rojas, @ayer, '08:00', '08:30', N'ATENDIDA',   N'Dolor en muela inferior', @recep),
    ((SELECT id FROM @p WHERE dni = N'47236981'), @rojas, @ayer, '08:30', '09:00', N'ATENDIDA',   N'Limpieza',                @recep),
    ((SELECT id FROM @p WHERE dni = N'72459813'), @rojas, @ayer, '09:00', '09:30', N'NO_ASISTIO', N'Control',                 @recep),
    ((SELECT id FROM @p WHERE dni = N'41983276'), @vega,  @ayer, '09:00', '09:45', N'ATENDIDA',   N'Control de brackets',     @recep);

-- La cancelada va aparte porque lleva su motivo, quién la canceló y cuándo (la base lo exige)
INSERT INTO cita (id_paciente, id_odontologo, fecha, hora_inicio, hora_fin, estado, motivo,
                  motivo_cancelacion, cancelado_por, cancelado_en, creado_por) VALUES
    ((SELECT id FROM @p WHERE dni = N'70315984'), @vega,  @ayer, '10:00', '10:30', N'CANCELADA',
     N'Evaluación de ortodoncia', N'El paciente avisó que tenía un viaje de trabajo', @recep, SYSDATETIME(), @recep);

-- Hoy
INSERT INTO cita (id_paciente, id_odontologo, fecha, hora_inicio, hora_fin, estado, motivo, creado_por) VALUES
    ((SELECT id FROM @p WHERE dni = N'46872315'), @rojas,  @hoy, '08:00', '08:30', N'PROGRAMADA', N'Sensibilidad dental',     @recep),
    ((SELECT id FROM @p WHERE dni = N'73641259'), @rojas,  @hoy, '08:30', '09:00', N'PROGRAMADA', N'Caries',                  @recep),
    ((SELECT id FROM @p WHERE dni = N'42597138'), @rojas,  @hoy, '10:00', '10:30', N'PROGRAMADA', N'Limpieza',                @recep),
    ((SELECT id FROM @p WHERE dni = N'71825346'), @vega,   @hoy, '09:00', '09:45', N'PROGRAMADA', N'Control de brackets',     @recep),
    ((SELECT id FROM @p WHERE dni = N'48136725'), @vega,   @hoy, '11:00', '11:45', N'PROGRAMADA', N'Evaluación de ortodoncia',@recep),
    ((SELECT id FROM @p WHERE dni = N'74592618'), @campos, @hoy, '15:00', '16:00', N'PROGRAMADA', N'Dolor intenso, posible endodoncia', @recep);

-- Mañana
INSERT INTO cita (id_paciente, id_odontologo, fecha, hora_inicio, hora_fin, estado, motivo, creado_por) VALUES
    ((SELECT id FROM @p WHERE dni = N'43718254'), @rojas,  @manana, '08:00', '08:30', N'PROGRAMADA', N'Consulta',          @recep),
    ((SELECT id FROM @p WHERE dni = N'70984352'), @rojas,  @manana, '09:00', '09:30', N'PROGRAMADA', N'Blanqueamiento',    @recep),
    ((SELECT id FROM @p WHERE dni = N'45291837'), @vega,   @manana, '10:00', '10:45', N'PROGRAMADA', N'Control de brackets', @recep),
    ((SELECT id FROM @p WHERE dni = N'72168945'), @campos, @manana, '16:00', '17:00', N'PROGRAMADA', N'Endodoncia, 2.ª sesión', @recep);

-- Hoy al mediodía: control de Rosa Chávez dentro de su plan de ortodoncia (para la demo de «Atender dentro del plan»)
INSERT INTO cita (id_paciente, id_odontologo, fecha, hora_inicio, hora_fin, estado, motivo, creado_por) VALUES
    ((SELECT id FROM @p WHERE dni = N'41983276'), @vega,   @hoy, '12:00', '12:30', N'PROGRAMADA', N'Control mensual de ortodoncia', @recep);

-- -------------------------------------------------------------
-- Atenciones de ayer: dos pendientes de cobro y una ya pagada
-- -------------------------------------------------------------
DECLARE @cita INT, @aten INT;

-- 1) Carlos Mendoza con la Dra. Rojas: consulta + radiografía + resina simple -> PAGADA
SET @cita = (SELECT id_cita FROM cita WHERE fecha = @ayer AND id_odontologo = @rojas AND hora_inicio = '08:00');
INSERT INTO atencion (id_cita, fecha_hora, observaciones, total, estado_pago)
VALUES (@cita, DATEADD(MINUTE, 480, CAST(@ayer AS DATETIME2(0))), N'Caries en pieza 36. Se restaura.', 205.00, N'PAGADA');
SET @aten = SCOPE_IDENTITY();
INSERT INTO detalle_atencion (id_atencion, id_tratamiento, cantidad, precio_unitario) VALUES
    (@aten, (SELECT id_tratamiento FROM tratamiento WHERE nombre = N'Consulta y diagnóstico'), 1, 50.00),
    (@aten, (SELECT id_tratamiento FROM tratamiento WHERE nombre = N'Radiografía periapical'), 1, 35.00),
    (@aten, (SELECT id_tratamiento FROM tratamiento WHERE nombre = N'Resina simple'),          1, 120.00);
INSERT INTO pago (id_atencion, monto, metodo, referencia, fecha_hora, id_usuario)
VALUES (@aten, 205.00, N'YAPE_PLIN', N'00004815', DATEADD(MINUTE, 515, CAST(@ayer AS DATETIME2(0))), @recep);

-- 2) María Quispe con la Dra. Rojas: profilaxis + flúor -> PENDIENTE
SET @cita = (SELECT id_cita FROM cita WHERE fecha = @ayer AND id_odontologo = @rojas AND hora_inicio = '08:30');
INSERT INTO atencion (id_cita, fecha_hora, observaciones, total)
VALUES (@cita, DATEADD(MINUTE, 510, CAST(@ayer AS DATETIME2(0))), N'Sarro moderado.', 120.00);
SET @aten = SCOPE_IDENTITY();
INSERT INTO detalle_atencion (id_atencion, id_tratamiento, cantidad, precio_unitario) VALUES
    (@aten, (SELECT id_tratamiento FROM tratamiento WHERE nombre = N'Profilaxis'),          1, 80.00),
    (@aten, (SELECT id_tratamiento FROM tratamiento WHERE nombre = N'Aplicación de flúor'), 1, 40.00);

-- -------------------------------------------------------------
-- Plan de tratamiento de Rosa Chávez con el Dr. Vega (ortodoncia), armado hace 40 días:
-- 12 cuotas mensuales de S/ 160.00; la primera ya pagada y la segunda vencida hace unos días
-- -------------------------------------------------------------
DECLARE @plan INT, @rosa INT = (SELECT id FROM @p WHERE dni = N'41983276');
DECLARE @inicioPlan DATE = DATEADD(DAY, -40, @hoy);
INSERT INTO plan_tratamiento (id_paciente, id_odontologo, diagnostico, creado_en, total, numero_cuotas)
VALUES (@rosa, @vega, N'Apiñamiento dental leve. Ortodoncia fija con controles mensuales.',
        DATEADD(HOUR, 10, CAST(@inicioPlan AS DATETIME2(0))), 1920.00, 12);
SET @plan = SCOPE_IDENTITY();
INSERT INTO detalle_plan (id_plan, id_tratamiento, cantidad, precio_unitario) VALUES
    (@plan, (SELECT id_tratamiento FROM tratamiento WHERE nombre = N'Consulta y diagnóstico'), 1,  50.00),
    (@plan, (SELECT id_tratamiento FROM tratamiento WHERE nombre = N'Radiografía periapical'), 2,  35.00),
    (@plan, (SELECT id_tratamiento FROM tratamiento WHERE nombre = N'Control de ortodoncia'), 12, 150.00);
-- Cuota n vence n-1 meses después del día en que se armó el plan
INSERT INTO cuota_plan (id_plan, numero, vence, monto)
SELECT @plan, n, DATEADD(MONTH, n - 1, @inicioPlan), 160.00
FROM (VALUES (1),(2),(3),(4),(5),(6),(7),(8),(9),(10),(11),(12)) AS c(n);
UPDATE cuota_plan SET pagada_en = DATEADD(HOUR, 10, CAST(@inicioPlan AS DATETIME2(0))), metodo = N'EFECTIVO', cobrado_por = @recep
WHERE id_plan = @plan AND numero = 1;

-- 3) Rosa Chávez con el Dr. Vega: control de ortodoncia -> CUBIERTA por su plan (no se cobra aparte)
SET @cita = (SELECT id_cita FROM cita WHERE fecha = @ayer AND id_odontologo = @vega AND hora_inicio = '09:00');
INSERT INTO atencion (id_cita, fecha_hora, observaciones, total, estado_pago, id_plan)
VALUES (@cita, DATEADD(MINUTE, 545, CAST(@ayer AS DATETIME2(0))), N'Se cambia arco superior.', 150.00, N'CUBIERTA', @plan);
SET @aten = SCOPE_IDENTITY();
INSERT INTO detalle_atencion (id_atencion, id_tratamiento, cantidad, precio_unitario) VALUES
    (@aten, (SELECT id_tratamiento FROM tratamiento WHERE nombre = N'Control de ortodoncia'), 1, 150.00);
GO

-- Resumen
SELECT 'usuarios' AS tabla, COUNT(*) AS filas FROM usuario
UNION ALL SELECT 'odontologos', COUNT(*) FROM odontologo
UNION ALL SELECT 'horarios', COUNT(*) FROM horario_odontologo
UNION ALL SELECT 'tratamientos', COUNT(*) FROM tratamiento
UNION ALL SELECT 'pacientes', COUNT(*) FROM paciente
UNION ALL SELECT 'citas', COUNT(*) FROM cita
UNION ALL SELECT 'atenciones', COUNT(*) FROM atencion
UNION ALL SELECT 'detalles', COUNT(*) FROM detalle_atencion
UNION ALL SELECT 'pagos', COUNT(*) FROM pago
UNION ALL SELECT 'planes', COUNT(*) FROM plan_tratamiento
UNION ALL SELECT 'cuotas', COUNT(*) FROM cuota_plan;
GO
