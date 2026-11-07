# OdontoCita

Aplicación web para gestionar un consultorio odontológico y ofrecer acceso individual a sus pacientes.

- El personal dispone de un panel de trabajo, gestión de pacientes, citas, horarios y odontólogos, registro de atenciones con sus detalles y catálogo de tratamientos.
- El administrador puede emitir y revocar invitaciones de un solo uso. El paciente activa su cuenta y accede a un portal independiente. Las secciones de citas, atenciones, pagos y perfil del portal se anuncian como próximas.
- La aplicación usa BCrypt para contraseñas, autorización por rol, sesiones autenticadas y protección CSRF en operaciones de escritura.

## Requisitos

JDK 21, Maven, MariaDB y Apache Tomcat 11. La aplicación usa Jakarta Servlet, JSP y JSTL, Hibernate ORM y JPA.

## Base de datos y despliegue

Para una instalación nueva, crea un esquema vacío y ejecuta los siguientes archivos en orden.

1. `sql/01_odontocita_schema.sql` crea el esquema base.
2. `sql/02_odontocita_datos_prueba.sql` es opcional. Carga datos ficticios y requiere que las tablas base estén vacías. Si se usa, ejecútalo antes de la migración.
3. `sql/migrations/03_portal_paciente.sql` agrega el rol de paciente, el vínculo con su cuenta y las invitaciones. Ejecútalo una vez, con el esquema de destino seleccionado.

Los scripts base seleccionan `odontocita_db` mediante `USE`. Para pruebas en otro esquema, adapta esa instrucción en copias de trabajo y verifica el destino antes de importar. En una instalación existente con el esquema base, respalda la base y aplica únicamente la migración incremental pendiente.

Configura la URL JDBC en `src/main/resources/META-INF/persistence.xml` y define `ODONTOCITA_DB_USER` y `ODONTOCITA_DB_PASSWORD` en el entorno del proceso Tomcat. Configura una cuenta administrativa con BCrypt según el procedimiento de tu instalación. La semilla ficticia no proporciona una cuenta lista para iniciar sesión.

```bash
mvn clean package
```

Despliega `target/OdontoCita.war` en Tomcat 11. Hibernate valida el esquema durante la inicialización de persistencia.

## Pruebas

`mvn test` ejecuta las pruebas unitarias. Las clases de integración `*IT` se seleccionan explícitamente. Usa instancias y esquemas desechables con sus datos iniciales y verifica el destino JDBC de cada clase antes de ejecutarla. Las pruebas de migración y activación usan esquemas aislados separados. Las pruebas heredadas de conexión y mapeo dependen de la configuración principal y requieren adaptación antes de ejecutarse en QA.
