-- phpMyAdmin SQL Dump
-- version 5.2.3
-- https://www.phpmyadmin.net/
--
-- Servidor: 127.0.0.1
-- Tiempo de generación: 04-11-2026 a las 21:59:14
-- Versión del servidor: 10.11.16-MariaDB
-- Versión de PHP: 8.5.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Base de datos: `odontocita_db`
--

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `atencion`
--

CREATE TABLE `atencion` (
  `id_atencion` int(11) NOT NULL,
  `id_cita` int(11) NOT NULL,
  `id_odontologo` int(11) NOT NULL,
  `fecha_hora` datetime NOT NULL DEFAULT current_timestamp(),
  `observaciones` varchar(500) DEFAULT NULL,
  `total` decimal(10,2) NOT NULL,
  `estado_pago` varchar(10) NOT NULL DEFAULT 'PENDIENTE'
) ;

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `cita`
--

CREATE TABLE `cita` (
  `id_cita` int(11) NOT NULL,
  `id_paciente` int(11) NOT NULL,
  `id_odontologo` int(11) NOT NULL,
  `fecha` date NOT NULL,
  `hora_inicio` time NOT NULL,
  `hora_fin` time NOT NULL,
  `estado` varchar(15) NOT NULL DEFAULT 'PROGRAMADA',
  `motivo` varchar(200) DEFAULT NULL,
  `creado_por` int(11) NOT NULL,
  `creado_en` datetime NOT NULL DEFAULT current_timestamp()
) ;

--
-- Volcado de datos para la tabla `cita`
--

INSERT INTO `cita` (`id_cita`, `id_paciente`, `id_odontologo`, `fecha`, `hora_inicio`, `hora_fin`, `estado`, `motivo`, `creado_por`, `creado_en`) VALUES

(1, 1, 1, '2026-11-03', '08:00:00', '08:30:00', 'PROGRAMADA', 'Consulta de demostracion 01', 2, '2026-11-03 16:48:00'),
(2, 2, 1, '2026-11-03', '09:00:00', '09:30:00', 'PROGRAMADA', 'Consulta de demostracion 02', 2, '2026-11-03 16:48:00'),
(3, 3, 2, '2026-11-03', '15:00:00', '15:30:00', 'PROGRAMADA', 'Consulta de demostracion 03', 2, '2026-11-03 16:48:00'),
(4, 4, 1, '2026-11-04', '10:00:00', '10:30:00', 'PROGRAMADA', 'Consulta de demostracion 04', 2, '2026-11-03 16:48:00'),
(5, 5, 2, '2026-11-04', '16:00:00', '16:30:00', 'PROGRAMADA', 'Consulta de demostracion 05', 2, '2026-11-03 16:48:00'),
(6, 6, 1, '2026-11-05', '11:00:00', '11:30:00', 'PROGRAMADA', 'Consulta de demostracion 06', 2, '2026-11-03 16:48:00'),
(7, 1, 1, '2026-11-04', '12:00:00', '12:30:00', 'CANCELADA', 'Consulta de demostracion 07', 1, '2026-11-03 18:12:51');


-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `detalle_atencion`
--

CREATE TABLE `detalle_atencion` (
  `id_detalle` int(11) NOT NULL,
  `id_atencion` int(11) NOT NULL,
  `id_tratamiento` int(11) NOT NULL,
  `cantidad` int(11) NOT NULL,
  `precio_unitario` decimal(10,2) NOT NULL
) ;

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `especialidad`
--

CREATE TABLE `especialidad` (
  `id_especialidad` int(11) NOT NULL,
  `nombre` varchar(100) NOT NULL,
  `activo` tinyint(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `especialidad`
--

INSERT INTO `especialidad` (`id_especialidad`, `nombre`, `activo`) VALUES
(1, 'Odontología general', 1),
(2, 'Ortodoncia', 1);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `horario_odontologo`
--

CREATE TABLE `horario_odontologo` (
  `id_horario` int(11) NOT NULL,
  `id_odontologo` int(11) NOT NULL,
  `dia_semana` tinyint(4) NOT NULL,
  `hora_inicio` time NOT NULL,
  `hora_fin` time NOT NULL,
  `activo` tinyint(1) NOT NULL DEFAULT 1
) ;

--
-- Volcado de datos para la tabla `horario_odontologo`
--

INSERT INTO `horario_odontologo` (`id_horario`, `id_odontologo`, `dia_semana`, `hora_inicio`, `hora_fin`, `activo`) VALUES
(1, 1, 1, '08:00:00', '13:00:00', 1),
(2, 1, 2, '08:00:00', '13:00:00', 1),
(3, 1, 3, '08:00:00', '13:00:00', 1),
(4, 1, 4, '08:00:00', '13:00:00', 1),
(5, 1, 5, '08:00:00', '13:00:00', 1),
(6, 1, 6, '08:00:00', '12:00:00', 1),
(7, 2, 1, '15:00:00', '20:00:00', 1),
(8, 2, 2, '15:00:00', '20:00:00', 1),
(9, 2, 3, '15:00:00', '20:00:00', 1),
(10, 2, 4, '15:00:00', '20:00:00', 1),
(11, 2, 5, '15:00:00', '20:00:00', 1);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `odontologo`
--

CREATE TABLE `odontologo` (
  `id_odontologo` int(11) NOT NULL,
  `nombres` varchar(80) NOT NULL,
  `apellidos` varchar(80) NOT NULL,
  `cop` varchar(20) NOT NULL,
  `id_especialidad` int(11) NOT NULL,
  `id_usuario` int(11) NOT NULL,
  `activo` tinyint(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `odontologo`
--

INSERT INTO `odontologo` (`id_odontologo`, `nombres`, `apellidos`, `cop`, `id_especialidad`, `id_usuario`, `activo`) VALUES

(1, 'Andrea', 'Odontologa Demo 01', 'COP-00001', 1, 3, 1),
(2, 'Martin', 'Odontologo Demo 02', 'COP-00002', 2, 4, 1);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `paciente`
--

CREATE TABLE `paciente` (
  `id_paciente` int(11) NOT NULL,
  `dni` char(8) NOT NULL,
  `nombres` varchar(80) NOT NULL,
  `apellidos` varchar(80) NOT NULL,
  `telefono` varchar(20) DEFAULT NULL,
  `fecha_nacimiento` date DEFAULT NULL,
  `activo` tinyint(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `paciente`
--

INSERT INTO `paciente` (`id_paciente`, `dni`, `nombres`, `apellidos`, `telefono`, `fecha_nacimiento`, `activo`) VALUES

(1, '70000001', 'Lucia', 'Paciente Demo 01', '900000001', '1998-04-12', 1),
(2, '70000002', 'Carlos', 'Paciente Demo 02', '900000002', '1985-11-03', 1),
(3, '70000003', 'Maria', 'Paciente Demo 03', '900000003', '2004-07-21', 1),
(4, '70000004', 'Jorge', 'Paciente Demo 04', NULL, '1972-01-30', 1),
(5, '70000005', 'Valeria', 'Paciente Demo 05', '900000005', NULL, 1),
(6, '70000006', 'Fernando', 'Paciente Demo 06', '900000006', '1990-09-15', 1),
(7, '79990001', 'Paciente', 'Demo 07', '999888666', '2000-06-15', 1);
-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `pago`
--

CREATE TABLE `pago` (
  `id_pago` int(11) NOT NULL,
  `id_atencion` int(11) NOT NULL,
  `monto` decimal(10,2) NOT NULL,
  `metodo` varchar(20) NOT NULL,
  `referencia` varchar(100) DEFAULT NULL,
  `fecha_hora` datetime NOT NULL DEFAULT current_timestamp(),
  `id_usuario` int(11) NOT NULL
) ;

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `rol`
--

CREATE TABLE `rol` (
  `id_rol` int(11) NOT NULL,
  `codigo` varchar(20) NOT NULL,
  `descripcion` varchar(100) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `rol`
--

INSERT INTO `rol` (`id_rol`, `codigo`, `descripcion`) VALUES
(1, 'ADMIN', 'Administrador'),
(2, 'RECEPCION', 'Recepcionista'),
(3, 'ODONTOLOGO', 'Odontólogo');

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `tratamiento`
--

CREATE TABLE `tratamiento` (
  `id_tratamiento` int(11) NOT NULL,
  `nombre` varchar(100) NOT NULL,
  `descripcion` varchar(250) DEFAULT NULL,
  `precio` decimal(10,2) NOT NULL,
  `activo` tinyint(1) NOT NULL DEFAULT 1
) ;

--
-- Volcado de datos para la tabla `tratamiento`
--

INSERT INTO `tratamiento` (`id_tratamiento`, `nombre`, `descripcion`, `precio`, `activo`) VALUES
(1, 'Consulta y evaluación', 'Revisión general y diagnóstico', 40.00, 1),
(2, 'Profilaxis (limpieza)', 'Limpieza dental con ultrasonido', 80.00, 1),
(3, 'Resina simple', 'Curación de caries en una pieza', 120.00, 1),
(4, 'Radiografía periapical', 'Radiografía de una pieza dental', 25.00, 1),
(5, 'Extracción simple', 'Extracción de pieza sin complicaciones', 100.00, 1),
(6, 'Aplicación de flúor', 'Prevención de caries', 35.00, 1);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `usuario`
--

CREATE TABLE `usuario` (
  `id_usuario` int(11) NOT NULL,
  `username` varchar(60) NOT NULL,
  `password_hash` varchar(100) NOT NULL,
  `id_rol` int(11) NOT NULL,
  `activo` tinyint(1) NOT NULL DEFAULT 1,
  `ultimo_acceso` datetime DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `usuario`
--

INSERT INTO `usuario` (`id_usuario`, `username`, `password_hash`, `id_rol`, `activo`, `ultimo_acceso`) VALUES
(1, 'admin', 'SIN_ACCESO_DEMO', 1, 1, NULL),
(2, 'recepcion', 'SIN_ACCESO_PA1', 2, 1, NULL),
(3, 'dra.torres', 'SIN_ACCESO_PA1', 3, 1, NULL),
(4, 'dr.salazar', 'SIN_ACCESO_PA1', 3, 1, NULL);

--
-- Índices para tablas volcadas
--

--
-- Indices de la tabla `atencion`
--
ALTER TABLE `atencion`
  ADD PRIMARY KEY (`id_atencion`),
  ADD UNIQUE KEY `id_cita` (`id_cita`),
  ADD KEY `fk_atencion_odontologo` (`id_odontologo`);

--
-- Indices de la tabla `cita`
--
ALTER TABLE `cita`
  ADD PRIMARY KEY (`id_cita`),
  ADD KEY `fk_cita_paciente` (`id_paciente`),
  ADD KEY `fk_cita_usuario` (`creado_por`),
  ADD KEY `idx_cita_odontologo_fecha` (`id_odontologo`,`fecha`);

--
-- Indices de la tabla `detalle_atencion`
--
ALTER TABLE `detalle_atencion`
  ADD PRIMARY KEY (`id_detalle`),
  ADD UNIQUE KEY `uq_detalle_tratamiento` (`id_atencion`,`id_tratamiento`),
  ADD KEY `fk_detalle_tratamiento` (`id_tratamiento`);

--
-- Indices de la tabla `especialidad`
--
ALTER TABLE `especialidad`
  ADD PRIMARY KEY (`id_especialidad`),
  ADD UNIQUE KEY `nombre` (`nombre`);

--
-- Indices de la tabla `horario_odontologo`
--
ALTER TABLE `horario_odontologo`
  ADD PRIMARY KEY (`id_horario`),
  ADD KEY `fk_horario_odontologo` (`id_odontologo`);

--
-- Indices de la tabla `odontologo`
--
ALTER TABLE `odontologo`
  ADD PRIMARY KEY (`id_odontologo`),
  ADD UNIQUE KEY `cop` (`cop`),
  ADD UNIQUE KEY `id_usuario` (`id_usuario`),
  ADD KEY `fk_odontologo_especialidad` (`id_especialidad`);

--
-- Indices de la tabla `paciente`
--
ALTER TABLE `paciente`
  ADD PRIMARY KEY (`id_paciente`),
  ADD UNIQUE KEY `dni` (`dni`);

--
-- Indices de la tabla `pago`
--
ALTER TABLE `pago`
  ADD PRIMARY KEY (`id_pago`),
  ADD UNIQUE KEY `id_atencion` (`id_atencion`),
  ADD KEY `fk_pago_usuario` (`id_usuario`);

--
-- Indices de la tabla `rol`
--
ALTER TABLE `rol`
  ADD PRIMARY KEY (`id_rol`),
  ADD UNIQUE KEY `codigo` (`codigo`);

--
-- Indices de la tabla `tratamiento`
--
ALTER TABLE `tratamiento`
  ADD PRIMARY KEY (`id_tratamiento`),
  ADD UNIQUE KEY `nombre` (`nombre`);

--
-- Indices de la tabla `usuario`
--
ALTER TABLE `usuario`
  ADD PRIMARY KEY (`id_usuario`),
  ADD UNIQUE KEY `username` (`username`),
  ADD KEY `fk_usuario_rol` (`id_rol`);

--
-- AUTO_INCREMENT de las tablas volcadas
--

--
-- AUTO_INCREMENT de la tabla `atencion`
--
ALTER TABLE `atencion`
  MODIFY `id_atencion` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT de la tabla `cita`
--
ALTER TABLE `cita`
  MODIFY `id_cita` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT de la tabla `detalle_atencion`
--
ALTER TABLE `detalle_atencion`
  MODIFY `id_detalle` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT de la tabla `especialidad`
--
ALTER TABLE `especialidad`
  MODIFY `id_especialidad` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=3;

--
-- AUTO_INCREMENT de la tabla `horario_odontologo`
--
ALTER TABLE `horario_odontologo`
  MODIFY `id_horario` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT de la tabla `odontologo`
--
ALTER TABLE `odontologo`
  MODIFY `id_odontologo` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=3;

--
-- AUTO_INCREMENT de la tabla `paciente`
--
ALTER TABLE `paciente`
  MODIFY `id_paciente` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=8;

--
-- AUTO_INCREMENT de la tabla `pago`
--
ALTER TABLE `pago`
  MODIFY `id_pago` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT de la tabla `rol`
--
ALTER TABLE `rol`
  MODIFY `id_rol` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=4;

--
-- AUTO_INCREMENT de la tabla `tratamiento`
--
ALTER TABLE `tratamiento`
  MODIFY `id_tratamiento` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT de la tabla `usuario`
--
ALTER TABLE `usuario`
  MODIFY `id_usuario` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=5;

--
-- Restricciones para tablas volcadas
--

--
-- Filtros para la tabla `atencion`
--
ALTER TABLE `atencion`
  ADD CONSTRAINT `fk_atencion_cita` FOREIGN KEY (`id_cita`) REFERENCES `cita` (`id_cita`),
  ADD CONSTRAINT `fk_atencion_odontologo` FOREIGN KEY (`id_odontologo`) REFERENCES `odontologo` (`id_odontologo`);

--
-- Filtros para la tabla `cita`
--
ALTER TABLE `cita`
  ADD CONSTRAINT `fk_cita_odontologo` FOREIGN KEY (`id_odontologo`) REFERENCES `odontologo` (`id_odontologo`),
  ADD CONSTRAINT `fk_cita_paciente` FOREIGN KEY (`id_paciente`) REFERENCES `paciente` (`id_paciente`),
  ADD CONSTRAINT `fk_cita_usuario` FOREIGN KEY (`creado_por`) REFERENCES `usuario` (`id_usuario`);

--
-- Filtros para la tabla `detalle_atencion`
--
ALTER TABLE `detalle_atencion`
  ADD CONSTRAINT `fk_detalle_atencion` FOREIGN KEY (`id_atencion`) REFERENCES `atencion` (`id_atencion`),
  ADD CONSTRAINT `fk_detalle_tratamiento` FOREIGN KEY (`id_tratamiento`) REFERENCES `tratamiento` (`id_tratamiento`);

--
-- Filtros para la tabla `horario_odontologo`
--
ALTER TABLE `horario_odontologo`
  ADD CONSTRAINT `fk_horario_odontologo` FOREIGN KEY (`id_odontologo`) REFERENCES `odontologo` (`id_odontologo`);

--
-- Filtros para la tabla `odontologo`
--
ALTER TABLE `odontologo`
  ADD CONSTRAINT `fk_odontologo_especialidad` FOREIGN KEY (`id_especialidad`) REFERENCES `especialidad` (`id_especialidad`),
  ADD CONSTRAINT `fk_odontologo_usuario` FOREIGN KEY (`id_usuario`) REFERENCES `usuario` (`id_usuario`);

--
-- Filtros para la tabla `pago`
--
ALTER TABLE `pago`
  ADD CONSTRAINT `fk_pago_atencion` FOREIGN KEY (`id_atencion`) REFERENCES `atencion` (`id_atencion`),
  ADD CONSTRAINT `fk_pago_usuario` FOREIGN KEY (`id_usuario`) REFERENCES `usuario` (`id_usuario`);

--
-- Filtros para la tabla `usuario`
--
ALTER TABLE `usuario`
  ADD CONSTRAINT `fk_usuario_rol` FOREIGN KEY (`id_rol`) REFERENCES `rol` (`id_rol`);
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
