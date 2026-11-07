package com.odontocita.dao;

import com.odontocita.model.Paciente;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.PasswordHashes;
import com.odontocita.security.Role;
import com.odontocita.service.InvitacionPacienteService;
import com.odontocita.service.AuthenticationService;
import jakarta.persistence.Persistence;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static com.odontocita.service.InvitacionPacienteService.Resultado.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ODONTOCITA_ACTIVACION_IT", matches = "true")
class ActivacionPacientePersistenceIT {

    private static final String SCHEMA = "odontocita_activacion_it";
    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1, "fixture", Role.ADMIN);

    @Test
    void invitationLifecycleAndConcurrentActivationsPreserveExistingRecords() throws Exception {
        try (var factory = Persistence.createEntityManagerFactory("odontocita", Map.of(
                "jakarta.persistence.jdbc.url", "jdbc:mariadb://127.0.0.1:13307/" + SCHEMA,
                "jakarta.persistence.jdbc.user", Objects.requireNonNull(System.getenv("ODONTOCITA_PORTAL_IT_USER")),
                "jakarta.persistence.jdbc.password", Objects.requireNonNullElse(System.getenv("ODONTOCITA_PORTAL_IT_PASSWORD"), ""),
                "hibernate.hbm2ddl.auto", "validate"))) {
            try (var em = factory.createEntityManager()) {
                assertEquals(SCHEMA, em.createNativeQuery("select database()").getSingleResult());
                assertEquals(0L, em.createNativeQuery("select count(*) from invitacion_paciente", Long.class).getSingleResult());
            }
            var dao = new InvitacionPacienteDao(() -> factory);
            var service = new InvitacionPacienteService(dao);
            String password = UUID.randomUUID().toString();

            String anterior = service.emitir(ADMIN, 1).orElseThrow();
            long anteriorId = service.consultar(ADMIN, 1).invitacionId();
            String vigente = service.emitir(ADMIN, 1).orElseThrow();
            assertFalse(anterior.equals(vigente));
            assertFalse(service.revocar(ADMIN, 1, anteriorId));
            assertEquals(CODIGO_INVALIDO, service.activar(anterior, "paciente.primero", password, password));
            assertEquals(CODIGO_INVALIDO, service.activar("a".repeat(43), "paciente.primero", password, password));

            String existente;
            try (var em = factory.createEntityManager()) {
                existente = em.createQuery("select u.username from Usuario u where u.id = 1", String.class).getSingleResult();
                var fila = (Object[]) em.createNativeQuery("""
                        select timestampdiff(second, creado_en, vence_en), octet_length(token_hash)
                        from invitacion_paciente where id_invitacion = :id
                        """, Object[].class).setParameter("id", service.consultar(ADMIN, 1).invitacionId()).getSingleResult();
                assertEquals(86400L, ((Number) fila[0]).longValue());
                assertEquals(32, ((Number) fila[1]).intValue());
            }
            assertEquals(USUARIO_DUPLICADO, service.activar(vigente, existente, password, password));
            assertEquals("Vigente", service.consultar(ADMIN, 1).estado());
            assertEquals(COMPLETADA, service.activar(vigente, "paciente.primero", password, password));
            assertEquals("Consumida", service.consultar(ADMIN, 1).estado());
            assertEquals(CODIGO_INVALIDO, service.activar(vigente, "paciente.reuso", password, password));
            assertTrue(service.emitir(ADMIN, 1).isEmpty());

            String revocada = service.emitir(ADMIN, 2).orElseThrow();
            assertTrue(service.revocar(ADMIN, 2, service.consultar(ADMIN, 2).invitacionId()));
            assertEquals("Revocada", service.consultar(ADMIN, 2).estado());
            assertEquals(CODIGO_INVALIDO, service.activar(revocada, "paciente.segundo", password, password));

            String vencida = service.emitir(ADMIN, 3).orElseThrow();
            try (var em = factory.createEntityManager()) {
                var tx = em.getTransaction();
                tx.begin();
                em.createNativeQuery("""
                        update invitacion_paciente set creado_en = utc_timestamp(6) - interval 2 day,
                            vence_en = utc_timestamp(6) - interval 1 day where id_paciente = 3
                        """).executeUpdate();
                tx.commit();
            }
            assertEquals("Vencida", service.consultar(ADMIN, 3).estado());
            assertEquals(CODIGO_INVALIDO, service.activar(vencida, "paciente.tercero", password, password));

            String concurrente = service.emitir(ADMIN, 4).orElseThrow();
            try (var pool = Executors.newFixedThreadPool(2)) {
                var inicio = new CountDownLatch(1);
                var primera = pool.submit(() -> {
                    inicio.await();
                    return service.activar(concurrente, "paciente.cuarto.a", password, password);
                });
                var segunda = pool.submit(() -> {
                    inicio.await();
                    return service.activar(concurrente, "paciente.cuarto.b", password, password);
                });
                inicio.countDown();
                var resultados = List.of(primera.get(15, TimeUnit.SECONDS), segunda.get(15, TimeUnit.SECONDS));
                assertTrue(resultados.containsAll(List.of(COMPLETADA, CODIGO_INVALIDO)));
            }

            try (var em = factory.createEntityManager()) {
                var ficha = em.find(Paciente.class, 1);
                var cuenta = ficha.getUsuario();
                assertEquals("paciente.primero", cuenta.getUsername());
                assertEquals(Role.PACIENTE.name(), cuenta.getRol().getCodigo());
                assertTrue(PasswordHashes.matches(password, cuenta.getPasswordHash()));
                assertNull(em.find(Paciente.class, 2).getUsuario());
                assertNull(em.find(Paciente.class, 3).getUsuario());
                assertEquals(6L, em.createQuery("select count(p) from Paciente p", Long.class).getSingleResult());
                assertEquals(6L, em.createQuery("select count(u) from Usuario u", Long.class).getSingleResult());
                assertEquals(existente, em.createQuery("select u.username from Usuario u where u.id = 1", String.class).getSingleResult());
                var usuarios = new UsuarioDao(() -> factory);
                var auth = new AuthenticationService(usuarios::findByUsername,
                        id -> usuarios.findActivePatientName(id).isPresent());
                String nombre = ficha.getNombres() + " " + ficha.getApellidos();
                assertEquals(nombre, usuarios.findActivePatientName(cuenta.getId()).orElseThrow());
                assertEquals(Role.PACIENTE, auth.authenticate(cuenta.getUsername(), password).orElseThrow().role());
                assertTrue(usuarios.findActivePatientName(ADMIN.id()).isEmpty());

                var tx = em.getTransaction();
                tx.begin();
                ficha.setActivo(false);
                tx.commit();
                assertTrue(usuarios.findActivePatientName(cuenta.getId()).isEmpty());
                assertTrue(auth.authenticate(cuenta.getUsername(), password).isEmpty());

                tx.begin();
                ficha.setActivo(true);
                ficha.setUsuario(null);
                tx.commit();
                assertTrue(usuarios.findActivePatientName(cuenta.getId()).isEmpty());
                assertTrue(auth.authenticate(cuenta.getUsername(), password).isEmpty());
            }
        }
    }
}
