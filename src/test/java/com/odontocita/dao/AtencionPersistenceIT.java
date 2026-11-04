package com.odontocita.dao;

import com.odontocita.model.Atencion;
import com.odontocita.model.AtencionData.*;
import com.odontocita.model.AtencionException;
import static com.odontocita.model.AtencionException.Motivo.*;
import com.odontocita.model.Cita;
import com.odontocita.model.Tratamiento;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import com.odontocita.service.AtencionService;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.LockModeType;
import jakarta.persistence.Persistence;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ODONTOCITA_ATENCIONES_IT", matches = "true")
class AtencionPersistenceIT {

    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1, "admin", Role.ADMIN);
    private static final AuthenticatedUser RECEPCION = new AuthenticatedUser(2, "recepcion", Role.RECEPCION);
    private static final AuthenticatedUser PROPIO = new AuthenticatedUser(3, "profesional", Role.ODONTOLOGO);
    private static final AuthenticatedUser AJENO = new AuthenticatedUser(4, "otro", Role.ODONTOLOGO);
    private static EntityManagerFactory factory;
    private static AtencionDao dao;
    private static AtencionService service;

    @BeforeAll
    static void conectar() {
        factory = Persistence.createEntityManagerFactory("odontocita", Map.of(
                "jakarta.persistence.jdbc.url", "jdbc:mariadb://127.0.0.1:13307/odontocita_atenciones_it",
                "jakarta.persistence.jdbc.user", "root",
                "jakarta.persistence.jdbc.password", "",
                "hibernate.hbm2ddl.auto", "validate"));
        dao = new AtencionDao(() -> factory);
        service = new AtencionService(dao);
        try (var em = factory.createEntityManager()) {
            assertEquals(0L, em.createQuery("select count(a) from Atencion a", Long.class).getSingleResult());
            assertEquals(6L, em.createQuery("select count(c) from Cita c where c.estado = :estado", Long.class)
                    .setParameter("estado", Cita.Estado.PROGRAMADA).getSingleResult());
        }
    }

    @AfterAll
    static void cerrar() {
        if (factory != null && factory.isOpen()) {
            factory.close();
        }
    }

    @Test
    void persistsMasterAndDetailsAndProtectsClinicalData() {
        assertFalse(service.citasElegibles(AJENO, 0, 100).stream().anyMatch(c -> c.id() == 1));
        assertEquals(6, service.tratamientosActivos(PROPIO).size());
        int id = service.registrar(PROPIO, registro(1, List.of(new Linea(1, 1), new Linea(4, 2))));
        assertEquals(Cita.Estado.ATENDIDA, estado(1));
        var clinica = assertInstanceOf(Clinica.class, service.consultar(ADMIN, id).orElseThrow());
        assertEquals("Control clínico", clinica.observaciones());
        assertEquals(new BigDecimal("90.00"), clinica.resumen().total());
        assertEquals(Atencion.EstadoPago.PENDIENTE, clinica.resumen().estadoPago());
        assertEquals(2, clinica.detalles().size());
        assertEquals(new BigDecimal("50.00"), clinica.detalles().get(1).subtotal());
        assertInstanceOf(Resumen.class, service.consultar(RECEPCION, id).orElseThrow());
        assertEquals(clinica, service.consultar(PROPIO, id).orElseThrow());
        assertTrue(service.consultar(AJENO, id).isEmpty());
        assertTrue(service.listar(PROPIO, 0, 100).stream().anyMatch(a -> a.id() == id));
        assertTrue(service.listar(AJENO, 0, 100).isEmpty());
        assertFalse(service.citasElegibles(PROPIO, 0, 100).stream().anyMatch(c -> c.id() == 1));

        cambiarPrecio(new BigDecimal("41.00"));
        try {
            var historica = (Clinica) service.consultar(ADMIN, id).orElseThrow();
            assertEquals(new BigDecimal("40.00"), historica.detalles().getFirst().precioUnitario());
            assertEquals(new BigDecimal("90.00"), historica.resumen().total());
        } finally {
            cambiarPrecio(new BigDecimal("40.00"));
        }
    }

    @Test
    void rollsBackMasterAndEarlierDetailsWhenDatabaseRejectsSecondDetail() {
        var entrada = registro(2, List.of(new Linea(1, 1), new Linea(4, 0)));
        var error = assertThrows(AtencionException.class,
                () -> dao.registrar(PROPIO.id(), entrada, precios -> precios.getFirst()));
        assertEquals(PERSISTENCIA, error.motivo());
        verificarSinAtencion(2, Cita.Estado.PROGRAMADA);
    }

    @Test
    void concurrentRegistrationsProduceOnlyOneAttention() throws Exception {
        var entrada = registro(4, List.of(new Linea(4, 1)));
        try (var executor = Executors.newFixedThreadPool(2)) {
            var inicio = new CountDownLatch(1);
            java.util.concurrent.Callable<Object> registrar = () -> {
                assertTrue(inicio.await(5, TimeUnit.SECONDS));
                try {
                    return service.registrar(PROPIO, entrada);
                } catch (AtencionException ex) {
                    return ex.motivo();
                }
            };
            var primera = executor.submit(registrar);
            var segunda = executor.submit(registrar);
            inicio.countDown();
            var resultados = List.of(primera.get(15, TimeUnit.SECONDS), segunda.get(15, TimeUnit.SECONDS));
            assertEquals(1, resultados.stream().filter(Integer.class::isInstance).count());
            assertTrue(resultados.contains(ATENCION_DUPLICADA));
            assertEquals(Cita.Estado.ATENDIDA, estado(4));
        }
    }

    @Test
    void waitsForCancellationAndRejectsCancelledAppointment() throws Exception {
        competirConCambio(5, AJENO, cita -> cita.setEstado(Cita.Estado.CANCELADA), CITA_NO_ELEGIBLE);
        verificarSinAtencion(5, Cita.Estado.CANCELADA);
    }

    @Test
    void waitsForRescheduleAndRejectsStaleForm() throws Exception {
        competirConCambio(6, PROPIO, cita -> cita.setFecha(cita.getFecha().plusDays(1)), PROGRAMACION_CAMBIADA);
        verificarSinAtencion(6, Cita.Estado.PROGRAMADA);
    }

    private static void competirConCambio(int id, AuthenticatedUser usuario, Consumer<Cita> cambio,
            AtencionException.Motivo motivo) throws Exception {
        var entrada = registro(id, List.of(new Linea(4, 1)));
        try (var executor = Executors.newSingleThreadExecutor(); var em = factory.createEntityManager()) {
            var tx = em.getTransaction();
            tx.begin();
            var cita = em.find(Cita.class, id, LockModeType.PESSIMISTIC_WRITE);
            cambio.accept(cita);
            var inicio = new CountDownLatch(1);
            var intento = executor.submit(() -> {
                inicio.countDown();
                return assertThrows(AtencionException.class, () -> service.registrar(usuario, entrada)).motivo();
            });
            assertTrue(inicio.await(5, TimeUnit.SECONDS));
            assertThrows(java.util.concurrent.TimeoutException.class,
                    () -> intento.get(250, TimeUnit.MILLISECONDS));
            tx.commit();
            assertEquals(motivo, intento.get(15, TimeUnit.SECONDS));
        }
    }

    private static Registro registro(int id, List<Linea> lineas) {
        try (var em = factory.createEntityManager()) {
            var cita = em.find(Cita.class, id);
            return new Registro(id, new Programacion(cita.getFecha(), cita.getHoraInicio(), cita.getHoraFin()),
                    "Control clínico", lineas);
        }
    }

    private static void cambiarPrecio(BigDecimal precio) {
        try (var em = factory.createEntityManager()) {
            em.getTransaction().begin();
            em.find(Tratamiento.class, 1).setPrecio(precio);
            em.getTransaction().commit();
        }
    }

    private static Cita.Estado estado(int id) {
        try (var em = factory.createEntityManager()) {
            return em.find(Cita.class, id).getEstado();
        }
    }

    private static void verificarSinAtencion(int id, Cita.Estado estado) {
        assertEquals(estado, estado(id));
        try (var em = factory.createEntityManager()) {
            assertEquals(0L, em.createQuery("select count(a) from Atencion a where a.cita.id = :id", Long.class)
                    .setParameter("id", id).getSingleResult());
            assertEquals(0L, em.createQuery("""
                    select count(d) from DetalleAtencion d where d.atencion.cita.id = :id
                    """, Long.class).setParameter("id", id).getSingleResult());
        }
    }
}

