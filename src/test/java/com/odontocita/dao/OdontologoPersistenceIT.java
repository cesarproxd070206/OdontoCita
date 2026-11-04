package com.odontocita.dao;

import com.odontocita.model.OdontologoData.*;
import com.odontocita.model.OdontologoException;
import static com.odontocita.model.OdontologoException.Motivo.*;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import com.odontocita.service.CitaService;
import com.odontocita.service.OdontologoService;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ODONTOCITA_ODONTOLOGOS_IT", matches = "true")
class OdontologoPersistenceIT {
    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final Clock CLOCK = Clock.system(LIMA);
    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1, "admin", Role.ADMIN);
    private static final AuthenticatedUser RECEPCION = new AuthenticatedUser(2, "recepcion", Role.RECEPCION);
    private static EntityManagerFactory factory;

    private static OdontologoService service;

    @BeforeAll
    static void conectar() {
        factory = factory("root", "");

        service = new OdontologoService(new OdontologoDao(() -> factory, CLOCK));
    }

    private static EntityManagerFactory factory(String user, String password) {
        return Persistence.createEntityManagerFactory("odontocita", Map.of(
                "jakarta.persistence.jdbc.url", "jdbc:mariadb://127.0.0.1:13308/odontocita_odontologos_it",
                "jakarta.persistence.jdbc.user", user,
                "jakarta.persistence.jdbc.password", password,
                "hibernate.hbm2ddl.auto", "validate"));
    }

    @AfterAll
    static void cerrar() {
        if (factory != null) factory.close();

    }

    @Test
    void createsEditsSearchesDeactivatesAndReactivates() {
        assertTrue(service.cuentasElegibles(ADMIN).stream().anyMatch(o -> o.id() == 11));
        assertTrue(service.especialidadesActivas(RECEPCION).stream().noneMatch(o -> o.id() == 11));
        int id = service.registrar(ADMIN, registro("COP-IT-11", 1, 11));
        service.editar(ADMIN, id, new Datos("Ana", "Valle", "COP-IT-11B", 2));
        service.editar(ADMIN, id, new Datos("Ana", "Valle", "COP-IT-11B", 2));
        var ficha = service.consultar(RECEPCION, id).orElseThrow();
        assertEquals("Valle", ficha.profesional().apellidos());
        assertEquals("COP-IT-11B", ficha.profesional().cop());
        assertEquals(2, ficha.profesional().especialidadId());
        assertTrue(service.listar(RECEPCION, "it-11b", 2, true, 1).registros().stream().anyMatch(r -> r.id() == id));
        assertTrue(service.cuentasElegibles(ADMIN).stream().noneMatch(o -> o.id() == 11));
        service.cambiarEstado(ADMIN, id, false);
        assertFalse(service.consultar(ADMIN, id).orElseThrow().profesional().activo());
        var owner = new AuthenticatedUser(11, "fixture", Role.ODONTOLOGO);
        assertTrue(service.consultar(owner, id).isPresent());
        assertTrue(service.consultar(owner, 1).isEmpty());
        service.cambiarEstado(ADMIN, id, true);
        assertTrue(service.consultar(ADMIN, id).orElseThrow().profesional().activo());
    }

    @Test
    void rejectsDuplicateAndInvalidReferencesWithoutInserting() {
        falla(CUENTA_VINCULADA, () -> service.registrar(ADMIN, registro("COP-IT-LINK", 1, 3)));
        falla(COP_DUPLICADO, () -> service.registrar(ADMIN, registro("cop-00001", 1, 12)));
        falla(CUENTA_NO_ELEGIBLE, () -> service.registrar(ADMIN, registro("COP-IT-ROLE", 1, 2)));
        falla(CUENTA_NO_ELEGIBLE, () -> service.registrar(ADMIN, registro("COP-IT-OFF", 1, 13)));
        falla(CUENTA_NO_ELEGIBLE, () -> service.registrar(ADMIN, registro("COP-IT-NO", 1, 999)));
        falla(ESPECIALIDAD_NO_DISPONIBLE, () -> service.registrar(ADMIN, registro("COP-IT-S1", 11, 12)));
        falla(ESPECIALIDAD_NO_DISPONIBLE, () -> service.registrar(ADMIN, registro("COP-IT-S2", 999, 12)));
        falla(ESPECIALIDAD_NO_DISPONIBLE, () -> service.editar(ADMIN, 1, new Datos("Cambio", "Torres", "COP-X", 999)));
        assertEquals("COP-00001", service.consultar(ADMIN, 1).orElseThrow().profesional().cop());
        assertTrue(service.cuentasElegibles(ADMIN).stream().anyMatch(o -> o.id() == 12));
    }

    @Test
    void concurrentRegistrationsKeepUniqueCopAndAccount() throws Exception {
        competir(registro("COP-RACE-1", 1, 14), registro("COP-RACE-2", 1, 14), CUENTA_VINCULADA);
        competir(registro("COP-RACE-3", 1, 15), registro("COP-RACE-3", 1, 16), COP_DUPLICADO);
    }

    @Test
    void deactivationWaitsForReservationAndRejectsProtectedAppointment() throws Exception {
        LocalDate fecha = LocalDate.now(CLOCK).plusWeeks(2).with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        var citas = new CitaDao(() -> factory);
        var citaService = new CitaService(citas, CLOCK);
        var bloqueada = new CountDownLatch(1);
        var confirmar = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var reserva = pool.submit(() -> citas.reserve(null, 1, 1, fecha, LocalTime.of(8, 0),
                    LocalTime.of(8, 30), null, 1, agenda -> {
                        assertTrue(agenda.agenda().dentistActive());
                        bloqueada.countDown();
                        esperar(confirmar);
                    }));
            try {
                esperar(bloqueada);
                var desactivar = pool.submit(() -> assertThrows(OdontologoException.class,
                        () -> service.cambiarEstado(ADMIN, 1, false)).motivo());
                assertThrows(java.util.concurrent.TimeoutException.class,
                        () -> desactivar.get(250, TimeUnit.MILLISECONDS));
                confirmar.countDown();
                int id = reserva.get(10, TimeUnit.SECONDS);
                assertEquals(CITAS_PROTEGIDAS, desactivar.get(10, TimeUnit.SECONDS));
                assertEquals(1, citaService.find(ADMIN, id).getOdontologo().getId());
                assertTrue(service.consultar(ADMIN, 1).orElseThrow().profesional().activo());
            } finally {
                confirmar.countDown();
            }
        }
    }

    @Test
    void protectsAnAppointmentInProgress() {
        try (var em = factory.createEntityManager()) {
            var cita = em.find(com.odontocita.model.Cita.class, 3);
            var enCurso = cita.getFecha().atTime(cita.getHoraInicio()).plusMinutes(1).atZone(LIMA);
            var servicio = new OdontologoService(new OdontologoDao(() -> factory,
                    Clock.fixed(enCurso.toInstant(), LIMA)));
            falla(CITAS_PROTEGIDAS, () -> servicio.cambiarEstado(ADMIN, 2, false));
        }
    }

    private static void competir(Registro uno, Registro dos, OdontologoException.Motivo esperado) throws Exception {
        try (var pool = Executors.newFixedThreadPool(2)) {
            var inicio = new CountDownLatch(1);
            var a = pool.submit(() -> registrarTras(inicio, uno));
            var b = pool.submit(() -> registrarTras(inicio, dos));
            inicio.countDown();
            var resultados = List.of(a.get(10, TimeUnit.SECONDS), b.get(10, TimeUnit.SECONDS));
            assertEquals(1, resultados.stream().filter(Integer.class::isInstance).count());
            assertTrue(resultados.contains(esperado) || resultados.contains(CONFLICTO));
        }
    }

    private static Object registrarTras(CountDownLatch inicio, Registro entrada) {
        esperar(inicio);
        try {
            return service.registrar(ADMIN, entrada);
        } catch (OdontologoException error) {
            return error.motivo();
        }
    }

    private static void esperar(CountDownLatch latch) {
        try {
            assertTrue(latch.await(10, TimeUnit.SECONDS));
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new AssertionError(error);
        }
    }

    private static Registro registro(String cop, int especialidad, int usuario) {
        return new Registro(new Datos("Ana", "Torres", cop, especialidad), usuario);
    }

    private static void falla(OdontologoException.Motivo motivo, Runnable operacion) {
        assertEquals(motivo, assertThrows(OdontologoException.class, operacion::run).motivo());
    }
}

