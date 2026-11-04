package com.odontocita.config;

import com.odontocita.dao.UsuarioDao;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MariaDbConnectionIT {

    private static final String URL = "jdbc:mariadb://127.0.0.1:3306/odontocita_db";
    private static final Set<String> EXPECTED_TABLES = Set.of(
            "rol", "usuario", "especialidad", "odontologo", "horario_odontologo",
            "paciente", "cita", "tratamiento", "atencion", "detalle_atencion", "pago");

    @Test
    void jdbcReadsOriginalTablesAndRecordCounts() throws SQLException {
        try (var connection = DriverManager.getConnection(URL,
                requiredEnvironmentVariable("ODONTOCITA_DB_USER"),
                requiredEnvironmentVariable("ODONTOCITA_DB_PASSWORD"))) {
            connection.setReadOnly(true);
            var actualTables = new HashSet<String>();
            try (var statement = connection.createStatement();
                    var rows = statement.executeQuery("""
                            SELECT TABLE_NAME
                            FROM information_schema.TABLES
                            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_TYPE = 'BASE TABLE'
                            """)) {
                while (rows.next()) {
                    actualTables.add(rows.getString(1));
                }
            }
            assertEquals(EXPECTED_TABLES, actualTables);
            assertEquals(6L, count(connection, "SELECT COUNT(*) FROM paciente WHERE id_paciente BETWEEN 1 AND 6"),
                    "pacientes originales del PA1");
            assertEquals(6L, count(connection, "SELECT COUNT(*) FROM cita WHERE id_cita BETWEEN 1 AND 6"),
                    "citas originales del PA1");
        }
    }

    @Test
    void jpaStartsAndExecutesReadOnlyQuery() {
        requiredEnvironmentVariable("ODONTOCITA_DB_USER");
        requiredEnvironmentVariable("ODONTOCITA_DB_PASSWORD");
        try (var factory = PersistenceConfig.createEntityManagerFactory();
                var entityManager = factory.createEntityManager()) {
            var database = entityManager.createNativeQuery("SELECT DATABASE()", String.class)
                    .getSingleResult();
            assertEquals("odontocita_db", database);
        }
    }

    @Test
    void daoReadsExistingAccountAndItsPa1Role() {
        requiredEnvironmentVariable("ODONTOCITA_DB_USER");
        requiredEnvironmentVariable("ODONTOCITA_DB_PASSWORD");
        try (var dao = new UsuarioDao()) {
            var user = dao.findByUsername("recepcion").orElseThrow();
            assertEquals("recepcion", user.getUsername());
            assertEquals("RECEPCION", user.getRol().getCodigo());
            assertTrue(dao.findByUsername("ausente_it_" + java.util.UUID.randomUUID()).isEmpty());
        }
    }

    private static long count(Connection connection, String sql) throws SQLException {
        try (var statement = connection.createStatement();
                var rows = statement.executeQuery(sql)) {
            assertTrue(rows.next());
            return rows.getLong(1);
        }
    }

    private static String requiredEnvironmentVariable(String name) {
        String value = System.getenv(name);
        assertTrue(value != null && !value.isBlank(), "Variable de entorno requerida: " + name);
        return value;
    }
}
