# OdontoCita

Sistema web para un consultorio dental: agenda de citas, registro de la atención con sus tratamientos y cobro.
Producto académico final del curso Desarrollo de Aplicaciones (USS, 2026-II).

## Tecnologías

- Java 21, Jakarta Servlet 6.1 + JSP 4.0 + JSTL 3.0 (patrón MVC por capas)
- Hibernate ORM 7.4 (JPA 3.2)
- SQL Server 2022 Express
- Apache Tomcat 11.0.26
- Bootstrap 5.3

## Instalación

**Requisitos:** JDK 21, Apache Tomcat 11, SQL Server 2022 (Express sirve) con TCP/IP activo en el puerto 1433,
NetBeans 22 (o Maven 3.9). La primera compilación necesita internet para bajar las librerías: casi todas vienen de
Maven Central, y la versión de OpenPDF que usa JasperReports, del repositorio de Jaspersoft (ya está en el `pom.xml`).

1. **Base de datos.** En SSMS, o desde la carpeta `sql`:
   ```
   sqlcmd -S localhost -E -f 65001 -i 01_esquema.sql
   sqlcmd -S localhost -E -f 65001 -i 02_datos_prueba.sql
   ```
2. **Driver de SQL Server en Tomcat.** Copiar `mssql-jdbc-12.8.1.jre11.jar` en `TOMCAT/lib` y
   `mssql-jdbc_auth-12.8.1.x64.dll` en `TOMCAT/bin`. Crear `TOMCAT/bin/setenv.bat` con:
   ```
   set "PATH=%CATALINA_HOME%\bin;%PATH%"
   ```
   Así el driver entra con la cuenta de Windows y no hace falta guardar contraseñas.
3. **Conexión.** Si el SQL Server no está en `localhost:1433`, cambiar la URL en `src/main/webapp/META-INF/context.xml`.
4. **Ejecutar.** Abrir el proyecto en NetBeans y darle Run, o `mvn package` y copiar `target/OdontoCitaWeb.war` a
   `TOMCAT/webapps`. Entrar a `http://localhost:8080/OdontoCitaWeb/`.

Al arrancar, Hibernate revisa que las 11 tablas coincidan con las entidades (`hbm2ddl=validate`). Si falta una tabla
o una columna no coincide, la aplicación no arranca y el registro de Tomcat dice cuál.

## Usuarios de demostración

Los crea `02_datos_prueba.sql`. Contraseña de todos: `Demo2026`. Son solo datos de prueba.

| Usuario | Rol |
|---|---|
| `admin` | Administrador |
| `recepcion` | Recepción |
| `dra.rojas`, `dr.vega`, `dra.campos` | Odontólogos |

## Estructura

```
src/main/java/pe/odontocita/
  modelo/       entidades JPA de las 11 tablas
  dao/          consultas JPA
  negocio/      reglas y transacciones
  controlador/  Servlets
  util/         fábrica de EntityManager
src/main/webapp/
  WEB-INF/plantilla/  cabecera, menú y pie comunes
  WEB-INF/vistas/     páginas JSP (no se abren directo, siempre pasan por su Servlet)
sql/            scripts de la base
```
