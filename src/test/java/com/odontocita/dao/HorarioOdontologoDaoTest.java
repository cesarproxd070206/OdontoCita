package com.odontocita.dao;

import com.odontocita.model.HorarioOdontologoData.Bloque;
import com.odontocita.model.HorarioOdontologoData.Franja;
import com.odontocita.model.HorarioOdontologoException;
import com.odontocita.model.Odontologo;
import jakarta.persistence.*;
import java.time.Clock;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class HorarioOdontologoDaoTest {
    @Test
    void locksProfessionalBeforeSnapshotAndRollsBackOnValidationConflict() {
        var factory = mock(EntityManagerFactory.class);
        var em = mock(EntityManager.class, RETURNS_DEEP_STUBS);
        var tx = em.getTransaction();
        when(factory.createEntityManager()).thenReturn(em);
        when(tx.isActive()).thenReturn(true);
        when(em.find(Odontologo.class, 1, LockModeType.PESSIMISTIC_WRITE)).thenReturn(new Odontologo());
        when(em.createQuery(anyString(), eq(Bloque.class)).setParameter("id", 1).getResultList()).thenReturn(List.of());
        var dao = new HorarioOdontologoDao(() -> factory, Clock.systemUTC());
        var conflict = new HorarioOdontologoException(HorarioOdontologoException.Motivo.SOLAPAMIENTO);
        assertSame(conflict, assertThrows(HorarioOdontologoException.class, () -> dao.guardar(1, null,
                new Franja(1, LocalTime.of(8, 0), LocalTime.NOON), true,
                (previo, nuevo, otros, citas) -> { throw conflict; })));
        var orden = inOrder(tx, em);
        orden.verify(tx).begin();
        orden.verify(em).find(Odontologo.class, 1, LockModeType.PESSIMISTIC_WRITE);
        orden.verify(em).createQuery(anyString(), eq(Bloque.class));
        orden.verify(tx).rollback();
        orden.verify(em).close();
        verify(em, never()).persist(any());
        verify(tx, never()).commit();
    }
}

