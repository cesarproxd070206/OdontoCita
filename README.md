# OdontoCita

Sistema web para un consultorio dental: agenda de citas, registro de la atención con sus tratamientos, cobro con
constancia en PDF y reportes. Producto académico final del curso Desarrollo de Aplicaciones (USS, 2026-II).

**Proceso principal:** recepción agenda la cita → el odontólogo registra la atención (maestro-detalle) → recepción
cobra y entrega la constancia → el administrador revisa los ingresos del mes.

**Plan de tratamiento:** el odontólogo presupuesta varios tratamientos (por ejemplo, una ortodoncia) y los reparte en
1 a 24 cuotas mensuales; recepción cobra las cuotas en orden. Las atenciones hechas dentro del plan quedan cubiertas:
no se cobran aparte y no pueden pasar de lo presupuestado.

## Tecnologías

- Java 21, Jakarta Servlet 6.1 + JSP 4.0 + JSTL 3.0 (patrón MVC por capas)
- Hibernate ORM 7.4 (JPA 3.2)
- SQL Server 2022 Express
- Apache Tomcat 11.0.26
- JasperReports 7.1 (constancia, agenda del día e ingresos del mes en PDF)
- Bootstrap 5.3 y Bootstrap Icons (van dentro del WAR: la demo funciona sin internet)
- JUnit 5 (pruebas de las reglas y de los PDF)

## Instalación

**Requisitos:** JDK 21, Apache Tomcat 11, SQL Server 2022 (Express sirve) y NetBeans 22 (o Maven 3.9).
La primera compilación necesita internet para bajar las librerías: casi todas vienen de Maven Central, y la versión
de OpenPDF que usa JasperReports, del repositorio de Jaspersoft (ya está configurado en el `pom.xml`).

1. **SQL Server con TCP/IP.** En *SQL Server Configuration Manager* → *Protocolos de SQLEXPRESS* → activar
   **TCP/IP** y, en sus propiedades (*IPAll*), poner el puerto **1433**. Reiniciar el servicio de SQL Server.

2. **Base de datos.** Desde la carpeta `sql` (o abriendo los dos archivos en SSMS):
   **Solo para la instalación inicial o para reiniciar una demo:** `01_esquema.sql` elimina y vuelve a crear
   las tablas de OdontoCita. Si la base ya contiene información que deseas conservar, no ejecutes ese script.
   Actualizar el archivo WAR no requiere recrear la base. Haz una copia de seguridad antes de cambiar el esquema.

   ```
   sqlcmd -S localhost -E -f 65001 -i 01_esquema.sql
   sqlcmd -S localhost -E -f 65001 -i 02_datos_prueba.sql
   ```
   El primero crea la base `odontocita` y sus 14 tablas; el segundo carga datos de prueba ficticios. Las citas de
   prueba se calculan desde el día en que se ejecuta el script (ayer, hoy y mañana), así la demo siempre tiene agenda.
   `-f 65001` es para que las tildes se guarden bien.

3. **Driver de SQL Server en Tomcat.** Bajar el *Microsoft JDBC Driver 12.8 for SQL Server* (ZIP) desde
   https://learn.microsoft.com/sql/connect/jdbc/download-microsoft-jdbc-driver-for-sql-server y copiar:
   - `mssql-jdbc-12.8.1.jre11.jar` → `TOMCAT/lib`
   - `auth/x64/mssql-jdbc_auth-12.8.1.x64.dll` → `TOMCAT/bin`

   Crear `TOMCAT/bin/setenv.bat` con esta línea:
   ```
   set "PATH=%CATALINA_HOME%\bin;%PATH%"
   ```
   Así la aplicación entra a SQL Server **con la cuenta de Windows** y no hay contraseñas guardadas en ningún archivo.
   La cuenta de Windows que ejecuta Tomcat debe tener acceso a la base (en una PC con SQL Server Express instalado por
   uno mismo ya lo tiene; si Tomcat corre como servicio, darle acceso a la cuenta del servicio).

4. **Conexión.** Si SQL Server no está en `localhost:1433`, cambiar la URL en `src/main/webapp/META-INF/context.xml`.

5. **Ejecutar.** Abrir el proyecto en NetBeans y darle *Run*, o compilar con `mvn package` y copiar
   `target/OdontoCitaWeb.war` a `TOMCAT/webapps`. Entrar a `http://localhost:8080/OdontoCitaWeb/`.

Al arrancar, Hibernate revisa que las 14 tablas coincidan con las entidades (`hbm2ddl=validate`). Si falta una tabla
o una columna no coincide, la aplicación no arranca y el registro de Tomcat dice cuál.

## Respaldo de la base

Antes de cambiar el esquema, y cada cierto tiempo en un consultorio real, sacar una copia:

```
sqlcmd -S localhost -E -Q "BACKUP DATABASE odontocita TO DISK = N'odontocita.bak' WITH INIT, CHECKSUM"
```
El archivo queda en la carpeta de respaldos de SQL Server (`...\MSSQL\Backup`). Para recuperarla, con Tomcat detenido:

```
sqlcmd -S localhost -E -Q "RESTORE DATABASE odontocita FROM DISK = N'odontocita.bak' WITH REPLACE"
```

## Usuarios de demostración

Los crea `02_datos_prueba.sql`. Contraseña de todos: `Demo2026`. Son solo datos de prueba: en un consultorio real se
cambian al instalar (Administración → Usuarios → Contraseña).

| Usuario | Rol | Qué puede hacer |
|---|---|---|
| `admin` | Administrador | Catálogos, odontólogos y horarios, usuarios, ver todo y los dos reportes |
| `recepcion` | Recepción | Pacientes, agenda, cobros, constancias y reporte de agenda |
| `dra.rojas`, `dr.vega`, `dra.campos` | Odontólogos | Su agenda, sus pacientes y registrar o corregir sus atenciones |

## Seguridad

- Contraseñas guardadas como hash BCrypt; tras 5 contraseñas equivocadas seguidas la cuenta se bloquea 15 minutos
  (el administrador la desbloquea al restablecer la contraseña).
- Permisos por rol en un filtro (`FiltroAcceso`) y, lo fino ("solo sus citas"), en la capa de negocio.
- En cada solicitud privada se comprueba que la cuenta siga activa y conserve su rol. Si se desactiva,
  se cierra su sesión en la siguiente solicitud; también se comprueba la ficha activa del odontólogo.
- Código anti-CSRF en todo formulario POST, texto escapado al mostrarlo y cabeceras contra *clickjacking*.
- Si se publica en internet, usar HTTPS y marcar la cookie de sesión como `secure` en `web.xml`.
- Límite conocido: en la instalación de prueba Tomcat entra a SQL Server con la cuenta de Windows de quien lo
  ejecuta, que suele ser administradora del servidor. En un consultorio real conviene una cuenta propia para la
  aplicación, con permiso solo de lectura y escritura sobre `odontocita`.

## Pruebas

```
mvn test
```
Corre las pruebas JUnit de las reglas de negocio (cruces de citas, totales, cobros, bloqueo de cuenta…) y genera
los tres PDF para revisar su contenido. No necesitan base de datos.

## Estructura

La agenda evita cruces tanto del odontólogo como del paciente, incluso cuando el paciente elige a otro
odontólogo. Se permite que una cita comience justo cuando termina la anterior.
Consulta `docs/MEJORAS_Y_SUSTENTACION.md` para probar los cambios y preparar su explicación.

```
src/main/java/pe/odontocita/
  modelo/       entidades JPA de las 14 tablas
  dao/          consultas JPA (una clase por tabla, más las de los reportes)
  negocio/      reglas y transacciones (aquí se revisan los permisos finos)
  controlador/  Servlets, uno por módulo
  seguridad/    login, logout, filtros de acceso y CSRF
  reporte/      armado de los PDF con JasperReports
  util/         EntityManager, plantilla de transacción, hora de Lima, paginación
src/main/resources/
  reportes/     diseños JasperReports (.jrxml): constancia, agenda e ingresos
src/main/webapp/
  WEB-INF/plantilla/  cabecera, menú, pie y piezas comunes
  WEB-INF/vistas/     páginas JSP (no se abren directo, siempre pasan por su Servlet)
  assets/             estilos y los dos scripts de ayuda (filas de la atención, vuelto del cobro)
sql/            scripts de la base: esquema y datos de prueba
```
