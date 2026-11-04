# OdontoCita

Sistema web de gestión odontológica desarrollado como proyecto académico de Ingeniería de Sistemas.

## Descripción

OdontoCita permite administrar procesos de atención odontológica mediante una aplicación web con autenticación, control de acceso por roles y conexión a una base de datos MariaDB.

## Tecnologías

- Java 21
- Jakarta Servlets, JSP y JSTL
- Hibernate ORM y JPA
- MariaDB
- Maven
- Apache Tomcat 11
- HTML, CSS y JavaScript
- NetBeans

## Funcionalidades

- Inicio y cierre de sesión.
- Panel principal (Dashboard).
- Gestión de pacientes.
- Gestión de citas odontológicas.
- Registro de atenciones y sus detalles.
- Gestión de odontólogos.
- Administración de horarios de atención.
- Control de acceso por roles.
- Protección CSRF en operaciones de modificación.

## Roles

- ADMIN: administración de los módulos autorizados.
- RECEPCION: operaciones administrativas y consultas permitidas.
- ODONTOLOGO: acceso a información y funciones clínicas autorizadas.

## Requisitos

- JDK 21
- Maven
- MariaDB
- Apache Tomcat 11

## Configuración

1. Crear la base de datos utilizando `sql/01_odontocita_schema.sql`.
2. Configurar un usuario de MariaDB con los permisos necesarios.
3. Definir las variables de entorno `ODONTOCITA_DB_USER` y `ODONTOCITA_DB_PASSWORD`.
4. Verificar la configuración de conexión en `src/main/resources/META-INF/persistence.xml`.
5. Compilar el proyecto:

```bash
mvn clean package
```

6. Desplegar el archivo WAR generado en Apache Tomcat 11.

El archivo `sql/02_odontocita_datos_prueba.sql` contiene datos ficticios para demostraciones y requiere las tablas vacías.

## Seguridad

El sistema utiliza contraseñas protegidas mediante hash, autorización por roles, sesiones autenticadas y validación CSRF. Las credenciales de la base de datos se obtienen de variables de entorno.

## Estado del proyecto

Se encuentran implementados los módulos de autenticación, Dashboard, Pacientes, Citas, Atenciones, Odontólogos y Horarios.

Proyecto académico en desarrollo.
