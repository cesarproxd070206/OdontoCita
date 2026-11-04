package com.odontocita.dao;

import com.odontocita.model.HorarioOdontologoData.Franja;
import com.odontocita.model.HorarioOdontologoException;
import static com.odontocita.model.HorarioOdontologoException.Motivo.*;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import com.odontocita.service.CitaService;
import com.odontocita.service.HorarioOdontologoService;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ODONTOCITA_HORARIOS_IT", matches = "true")
class HorarioOdontologoPersistenceIT {

    private static final Clock CLOCK = Clock.system(ZoneId.of("America/Lima"));
    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1, "admin", Role.ADMIN);
    private static final AuthenticatedUser RECEPCION = new AuthenticatedUser(2, "recepcion", Role.RECEPCION);
    private static final AuthenticatedUser ODONTOLOGO = new AuthenticatedUser(3, "odontologo", Role.ODONTOLOGO);
    private static EntityManagerFactory factory;
    private static HorarioOdontologoService service;
    private static CitaDao citas;

    @BeforeAll
    static void conectar() {
        factory = Persistence.createEntityManagerFactory("odontocita", Map.of(
                "jakarta.persistence.jdbc.url", "jdbc:mariadb://127.0.0.1:13309/odontocita_horarios_it",
                "jakarta.persistence.jdbc.user", "root",
                "jakarta.persistence.jdbc.password", "",
                "hibernate.hbm2ddl.auto", "validate"));
        service = new HorarioOdontologoService(new HorarioOdontologoDao(() -> factory, CLOCK));
        citas = new CitaDao(() -> factory);
    }

    @AfterAll
    static void cerrar() {
        if (factory != null) factory.close();
    }

    @Test
    void registersEditsAndChangesStateWithScopedReads() {
        var tarde = franja(7, 14, 18);
        int id = service.registrar(ADMIN, 2, tarde);
        int contiguo = service.registrar(ADMIN, 2, franja(7, 10, 14));
        assertEquals(List.of(contiguo, id), service.semanal(RECEPCION, 2, true).getLast().bloques()
                .stream().filter(b -> b.id() == id || b.id() == contiguo).map(b -> b.id()).toList());
        assertTrue(service.consultar(ODONTOLOGO, id).isEmpty());
        falla(NO_ENCONTRADO, () -> service.listar(ODONTOLOGO, 2, null));
        assertEquals(List.of(1), service.profesionalesElegibles(ODONTOLOGO).stream().map(o -> o.id()).toList());
        falla(DUPLICADO, () -> service.registrar(ADMIN, 2, tarde));
        falla(SOLAPAMIENTO, () -> service.registrar(ADMIN, 2, franja(7, 13, 15)));
        falla(SOLAPAMIENTO, () -> service.registrar(ADMIN, 2, franja(7, 15, 17)));
        falla(NO_ENCONTRADO, () -> service.editar(ADMIN, 1, id, tarde));
        service.cambiarEstado(ADMIN, 2, id, false);
        assertEquals(id, falla(REACTIVAR_EXISTENTE, () -> service.registrar(ADMIN, 2, tarde)).bloqueExistente());
        assertTrue(service.listar(RECEPCION, 2, false).stream().anyMatch(b -> b.id() == id));
        service.editar(ADMIN, 2, id, franja(6, 13, 17));
        service.cambiarEstado(ADMIN, 2, id, true);
        assertEquals(franja(6, 13, 17), service.consultar(RECEPCION, id).orElseThrow().franja());
        falla(ODONTOLOGO_INACTIVO, () -> service.registrar(ADMIN, 11, tarde));
    }

    @Test
    void rejectsAppointmentSpanningTwoAdjacentBlocksThroughExistingCitaService() {
        service.registrar(ADMIN, 2, franja(6, 8, 10));
        service.registrar(ADMIN, 2, franja(6, 10, 12));
        var citasService = new CitaService(citas, CLOCK);
        assertThrows(IllegalArgumentException.class, () -> citasService.save(ADMIN, null, 1, 2,
                fecha(DayOfWeek.SATURDAY), LocalTime.of(9, 30), LocalTime.of(10, 30), null));
    }

    @Test
    void coordinatesWithReservationAndRescheduleWhilePreservingCoverage() throws Exception {
        LocalDate lunes = fecha(DayOfWeek.MONDAY);
        int reservado = competirConCita(null, lunes, 8, () -> service.cambiarEstado(ADMIN, 1, 1, false));
        int reprogramado = competirConCita(4, lunes.plusWeeks(1), 9,
                () -> service.editar(ADMIN, 1, 1, franja(1, 10, 13)));
        assertEquals(4, reprogramado);
        assertTrue(service.consultar(ADMIN, 1).orElseThrow().activo());
        assertEquals(franja(1, 8, 13), service.consultar(ADMIN, 1).orElseThrow().franja());
        service.editar(ADMIN, 1, 1, franja(1, 8, 12));
        assertEquals(lunes, citas.find(reservado, null).getFecha());
        assertEquals(lunes.plusWeeks(1), citas.find(reprogramado, null).getFecha());
    }

    @Test
    void serializesSimultaneousCreatesEditsActivationsAndDeactivations() throws Exception {
        try (var pool = Executors.newFixedThreadPool(2)) {
            var inicio = new CountDownLatch(1);
            Callable<Object> alta = () -> ejecutar(inicio, () -> service.registrar(ADMIN, 1, franja(7, 8, 10)));
            var a = pool.submit(alta);
            var b = pool.submit(alta);
            inicio.countDown();
            var altas = List.of(a.get(10, TimeUnit.SECONDS), b.get(10, TimeUnit.SECONDS));
            assertTrue(altas.contains(DUPLICADO));
            int activo = (Integer) altas.stream().filter(Integer.class::isInstance).findFirst().orElseThrow();
            int segundo = service.registrar(ADMIN, 1, franja(7, 11, 13));
            service.cambiarEstado(ADMIN, 1, segundo, false);

            var cambio = new CountDownLatch(1);
            var edicion = pool.submit(() -> ejecutar(cambio, () -> {
                service.editar(ADMIN, 1, activo, franja(7, 8, 12));
                return true;
            }));
            var activacion = pool.submit(() -> ejecutar(cambio, () -> {
                service.cambiarEstado(ADMIN, 1, segundo, true);
                return true;
            }));
            cambio.countDown();
            var resultados = List.of(edicion.get(10, TimeUnit.SECONDS), activacion.get(10, TimeUnit.SECONDS));
            assertEquals(1, resultados.stream().filter(Boolean.TRUE::equals).count());
            assertTrue(resultados.contains(SOLAPAMIENTO));

            var baja = new CountDownLatch(1);
            var desactivar = pool.submit(() -> ejecutar(baja, () -> {
                service.cambiarEstado(ADMIN, 1, activo, false);
                return true;
            }));
            var registrar = pool.submit(() -> ejecutar(baja, () -> service.registrar(ADMIN, 1, franja(7, 8, 9))));
            baja.countDown();
            assertEquals(true, desactivar.get(10, TimeUnit.SECONDS));
            Object resultado = registrar.get(10, TimeUnit.SECONDS);
            assertTrue(resultado instanceof Integer || resultado == SOLAPAMIENTO);
            assertFalse(service.consultar(ADMIN, activo).orElseThrow().activo());
        }
    }

    private static int competirConCita(Integer id, LocalDate fecha, int hora, Runnable cambio) throws Exception {
        var bloqueada = new CountDownLatch(1);
        var confirmar = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var cita = pool.submit(() -> citas.reserve(id, 1, 1, fecha, LocalTime.of(hora, 0),
                    LocalTime.of(hora, 30), null, 1, agenda -> {
                        bloqueada.countDown();
                        esperar(confirmar);
                    }));
            try {
                esperar(bloqueada);
                var intento = pool.submit(() -> falla(CITAS_PROTEGIDAS, cambio));
                assertThrows(TimeoutException.class, () -> intento.get(250, TimeUnit.MILLISECONDS));
                confirmar.countDown();
                int registrada = cita.get(10, TimeUnit.SECONDS);
                assertTrue(intento.get(10, TimeUnit.SECONDS).citasAfectadas().stream().anyMatch(c -> c.id() == registrada));
                return registrada;
            } finally {
                confirmar.countDown();
            }
        }
    }

    private static Object ejecutar(CountDownLatch latch, Callable<?> accion) throws Exception {
        esperar(latch);
        try {
            return accion.call();
        } catch (HorarioOdontologoException ex) {
            return ex.motivo();
        }
    }

    private static void esperar(CountDownLatch latch) {
        try {
            assertTrue(latch.await(10, TimeUnit.SECONDS));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AssertionError(ex);
        }
    }

    private static LocalDate fecha(DayOfWeek dia) {
        return LocalDate.now(CLOCK).plusWeeks(2).with(TemporalAdjusters.next(dia));
    }

    private static Franja franja(int dia, int inicio, int fin) {
        return new Franja(dia, LocalTime.of(inicio, 0), LocalTime.of(fin, 0));
    }

    private static HorarioOdontologoException falla(HorarioOdontologoException.Motivo motivo, Runnable accion) {
        var error = assertThrows(HorarioOdontologoException.class, accion::run);
        assertEquals(motivo, error.motivo());
        return error;
    }
}

