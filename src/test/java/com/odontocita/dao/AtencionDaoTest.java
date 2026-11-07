package com.odontocita.dao;

import com.odontocita.model.*;
import com.odontocita.model.AtencionData.*;
import static com.odontocita.model.AtencionException.Motivo.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AtencionDaoTest {

    private static final Programacion HORARIO = new Programacion(LocalDate.of(2026, 1, 1),
            LocalTime.of(8, 0), LocalTime.of(9, 0));
    private static final Registro REGISTRO = new Registro(1, HORARIO, null, List.of(new Linea(4, 1)));
    private final EntityManagerFactory factory = mock(EntityManagerFactory.class);
    private final EntityManager em = mock(EntityManager.class, RETURNS_DEEP_STUBS);
    private final EntityTransaction tx = em.getTransaction();
    private final AtencionDao dao = new AtencionDao(() -> factory);
    private final Cita cita = mock(Cita.class, RETURNS_DEEP_STUBS);

    AtencionDaoTest() {
        when(factory.createEntityManager()).thenReturn(em);
        when(tx.isActive()).thenReturn(true);
        when(cita.getOdontologo().getUsuario().getId()).thenReturn(3);
        when(cita.getEstado()).thenReturn(Cita.Estado.PROGRAMADA);
        when(cita.getFecha()).thenReturn(HORARIO.fecha());
        when(cita.getHoraInicio()).thenReturn(HORARIO.inicio());
        when(cita.getHoraFin()).thenReturn(HORARIO.fin());
        when(em.createQuery(anyString(), eq(Integer.class)).setParameter(eq("cita"), any())
                .getSingleResultOrNull()).thenReturn(null);
    }

    @Test
    void rejectsMissingForeignUnscheduledAndDuplicateAppointments() {
        when(em.find(Cita.class, 1, LockModeType.PESSIMISTIC_WRITE)).thenReturn(null);
        registrarFalla(3, CITA_INEXISTENTE);
        when(em.find(Cita.class, 1, LockModeType.PESSIMISTIC_WRITE)).thenReturn(cita);
        registrarFalla(4, NO_AUTORIZADO);
        when(cita.getEstado()).thenReturn(Cita.Estado.CANCELADA);
        registrarFalla(3, CITA_NO_ELEGIBLE);
        when(em.createQuery(anyString(), eq(Integer.class)).setParameter(eq("cita"), any())
                .getSingleResultOrNull()).thenReturn(9);
        registrarFalla(3, ATENCION_DUPLICADA);
        verify(em, never()).persist(any());
        verify(tx, times(4)).rollback();
    }

    @Test
    void rejectsChangedScheduleAndUnavailableTreatments() {
        when(em.find(Cita.class, 1, LockModeType.PESSIMISTIC_WRITE)).thenReturn(cita);
        when(cita.getHoraInicio()).thenReturn(LocalTime.NOON);
        registrarFalla(3, PROGRAMACION_CAMBIADA);
        when(cita.getHoraInicio()).thenReturn(HORARIO.inicio());
        var inactivo = new Tratamiento();
        inactivo.setActivo(false);
        when(em.find(Tratamiento.class, 4, LockModeType.PESSIMISTIC_READ)).thenReturn(null, inactivo);
        registrarFalla(3, TRATAMIENTO_NO_DISPONIBLE);
        registrarFalla(3, TRATAMIENTO_NO_DISPONIBLE);
        verify(em, never()).persist(any());
    }

    @Test
    void rollsBackAndClosesResourcesAfterDetailFailure() {
        when(em.find(Cita.class, 1, LockModeType.PESSIMISTIC_WRITE)).thenReturn(cita);
        var tratamiento = new Tratamiento();
        tratamiento.setPrecio(new BigDecimal("25.00"));
        when(em.find(Tratamiento.class, 4, LockModeType.PESSIMISTIC_READ)).thenReturn(tratamiento);
        doThrow(new PersistenceException("internal")).when(em).persist(any(DetalleAtencion.class));
        registrarFalla(3, PERSISTENCIA);
        var orden = inOrder(tx, em);
        orden.verify(tx).begin();
        orden.verify(em).find(Cita.class, 1, LockModeType.PESSIMISTIC_WRITE);
        orden.verify(em).persist(any(Atencion.class));
        orden.verify(em).persist(any(DetalleAtencion.class));
        orden.verify(tx).rollback();
        orden.verify(em).close();
        verify(tx, never()).commit();
        verify(cita, never()).setEstado(any());
    }

    @Test
    void rollsBackWhenConditionalStatusUpdateDoesNotMatch() {
        when(em.find(Cita.class, 1, LockModeType.PESSIMISTIC_WRITE)).thenReturn(cita);
        var tratamiento = new Tratamiento();
        tratamiento.setPrecio(new BigDecimal("25.00"));
        when(em.find(Tratamiento.class, 4, LockModeType.PESSIMISTIC_READ)).thenReturn(tratamiento);
        var update = mock(Query.class, RETURNS_SELF);
        when(em.createQuery(contains("update Cita c set c.estado = :atendida"))).thenReturn(update);
        when(update.executeUpdate()).thenReturn(0);

        registrarFalla(3, CONFLICTO);

        var orden = inOrder(em, update, tx);
        orden.verify(em).find(Cita.class, 1, LockModeType.PESSIMISTIC_WRITE);
        orden.verify(em).persist(any(Atencion.class));
        orden.verify(em).persist(any(DetalleAtencion.class));
        orden.verify(update).executeUpdate();
        orden.verify(tx).rollback();
        verify(update).setParameter("id", 1);
        verify(update).setParameter("programada", Cita.Estado.PROGRAMADA);
        verify(update).setParameter("atendida", Cita.Estado.ATENDIDA);
        verify(tx, never()).commit();
        verify(cita, never()).setEstado(any());
    }

    private void registrarFalla(int owner, AtencionException.Motivo motivo) {
        assertEquals(motivo, assertThrows(AtencionException.class,
                () -> dao.registrar(owner, REGISTRO, precios -> precios.getFirst())).motivo());
    }
}

