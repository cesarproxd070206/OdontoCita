package com.odontocita.config;

import com.odontocita.model.Paciente;
import com.odontocita.model.Rol;
import com.odontocita.model.Usuario;
import com.odontocita.security.PasswordHashes;
import jakarta.persistence.Persistence;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ODONTOCITA_PORTAL_IT", matches = "true")
class PortalPacienteMigrationIT {

    private static final String SCHEMA = "odontocita_portal_it";
    private static final String URL = "jdbc:mariadb://127.0.0.1:13307/" + SCHEMA;
    private static final String FICHAS = """
            select id_paciente, dni, nombres, apellidos, telefono, fecha_nacimiento, activo
            from paciente order by id_paciente
            """;

    @Test
    void migratesOriginalSchemaAndEnforcesAccountAndInvitationIntegrity() throws Exception {
        String user = Objects.requireNonNull(System.getenv("ODONTOCITA_PORTAL_IT_USER"));
        String secret = Objects.requireNonNullElse(System.getenv("ODONTOCITA_PORTAL_IT_PASSWORD"), "");
        try (var db = DriverManager.getConnection(URL, user, secret)) {
            assertEquals(SCHEMA, valor(db, "select database()"));
            var fichas = filas(db, FICHAS);
            var roles = filas(db, "select id_rol, codigo, descripcion from rol order by id_rol");
            var usuarios = valorChecksum(db);
            assertEquals(6, fichas.size());
            assertEquals(3, roles.size());
            assertEquals(4L, valor(db, "select count(*) from usuario"));
            assertEquals(0L, valor(db, """
                    select count(*) from information_schema.columns
                    where table_schema = database() and table_name = 'paciente' and column_name = 'id_usuario'
                    """));

            String migracion = Files.readString(Path.of("sql/migrations/03_portal_paciente.sql"));
            for (String sentencia : migracion.split(";")) {
                if (!sentencia.isBlank()) ejecutar(db, sentencia);
            }

            assertEquals(fichas, filas(db, FICHAS));
            assertEquals(roles, filas(db, "select id_rol, codigo, descripcion from rol where codigo <> 'PACIENTE' order by id_rol"));
            assertTrue(Objects.equals(usuarios, valorChecksum(db)), "Los usuarios originales deben conservarse.");
            assertEquals(1L, valor(db, "select count(*) from rol where codigo = 'PACIENTE'"));
            assertEquals(6L, valor(db, "select count(*) from paciente where id_usuario is null"));

            int cuenta = vincularConJpa(user, secret);
            assertEquals(cuenta, valor(db, "select id_usuario from paciente where id_paciente = 1"));
            assertEquals(5L, valor(db, "select count(*) from paciente where id_usuario is null"));
            rechaza(db, 1062, "update paciente set id_usuario = " + cuenta + " where id_paciente = 2");
            rechaza(db, 1452, "update paciente set id_usuario = -1 where id_paciente = 2");

            String insertar = """
                    insert into invitacion_paciente (id_paciente, id_emisor, token_hash, vence_en)
                    values (%s, %s, unhex(sha2('%s', 256)), current_timestamp(6) + interval 1 day)
                    """;
            String emisor = "(select u.id_usuario from usuario u join rol r on u.id_rol = r.id_rol"
                    + " where r.codigo = 'ADMIN' order by u.id_usuario limit 1)";
            ejecutar(db, insertar.formatted(2, emisor, "fixture"));
            rechaza(db, 1062, insertar.formatted(3, emisor, "fixture"));
            rechaza(db, 1452, insertar.formatted(-1, emisor, "ficha-inexistente"));
            rechaza(db, 1452, insertar.formatted(3, -1, "emisor-inexistente"));
            assertEquals(1L, valor(db, "select count(*) from invitacion_paciente"));
        }
    }

    private static int vincularConJpa(String user, String secret) {
        try (var factory = Persistence.createEntityManagerFactory("odontocita", Map.of(
                "jakarta.persistence.jdbc.url", URL,
                "jakarta.persistence.jdbc.user", user,
                "jakarta.persistence.jdbc.password", secret,
                "hibernate.hbm2ddl.auto", "validate"));
                var em = factory.createEntityManager()) {
            var tx = em.getTransaction();
            tx.begin();
            var paciente = em.find(Paciente.class, 1);
            assertNull(paciente.getUsuario());
            var rol = em.createQuery("from Rol where codigo = 'PACIENTE'", Rol.class).getSingleResult();
            var cuenta = new Usuario();
            cuenta.setUsername("portal.fixture");
            cuenta.setPasswordHash(PasswordHashes.generate(UUID.randomUUID().toString()));
            cuenta.setRol(rol);
            em.persist(cuenta);
            paciente.setUsuario(cuenta);
            tx.commit();
            em.clear();
            assertEquals(cuenta.getId(), em.find(Paciente.class, 1).getUsuario().getId());
            return cuenta.getId();
        }
    }

    private static Object valorChecksum(Connection db) throws SQLException {
        return filas(db, "checksum table usuario").getFirst().get(1);
    }

    private static Object valor(Connection db, String sql) throws SQLException {
        return filas(db, sql).getFirst().getFirst();
    }

    private static List<List<Object>> filas(Connection db, String sql) throws SQLException {
        try (var stmt = db.createStatement(); var result = stmt.executeQuery(sql)) {
            List<List<Object>> filas = new ArrayList<>();
            while (result.next()) {
                Object[] fila = new Object[result.getMetaData().getColumnCount()];
                for (int i = 0; i < fila.length; i++) {
                    fila[i] = result.getObject(i + 1);
                }
                filas.add(Arrays.asList(fila));
            }
            return filas;
        }
    }

    private static void ejecutar(Connection db, String sql) throws SQLException {
        try (var stmt = db.createStatement()) {
            stmt.executeUpdate(sql);
        }
    }

    private static void rechaza(Connection db, int codigo, String sql) {
        assertEquals(codigo, assertThrows(SQLException.class, () -> ejecutar(db, sql)).getErrorCode());
    }
}
