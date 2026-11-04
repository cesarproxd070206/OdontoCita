package com.odontocita.dao;

import com.odontocita.model.Odontologo;
import com.odontocita.model.OdontologoException;
import jakarta.persistence.*;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OdontologoDaoTest {
    @Test
    void failedStateUpdateRollsBackAndClosesAfterProfessionalLock() {
        var factory = mock(EntityManagerFactory.class);
        var em = mock(EntityManager.class, RETURNS_DEEP_STUBS);
        var tx = em.getTransaction();
        when(factory.createEntityManager()).thenReturn(em);
        when(tx.isActive()).thenReturn(true);
        var dao = new OdontologoDao(() -> factory, Clock.systemUTC());
        when(em.find(Odontologo.class, 1, LockModeType.PESSIMISTIC_WRITE)).thenReturn(new Odontologo());
        when(em.createQuery(contains("select c.id"), eq(Integer.class)).setParameter(eq("id"), any())
                .setParameter(eq("estado"), any()).setParameter(eq("hoy"), any())
                .setParameter(eq("hora"), any()).setMaxResults(1).getResultList()).thenReturn(java.util.List.of());
        var update = mock(Query.class, RETURNS_SELF);
        when(em.createQuery(contains("set o.activo"))).thenReturn(update);
        when(update.executeUpdate()).thenThrow(new PersistenceException());
        assertEquals(OdontologoException.Motivo.PERSISTENCIA,
                assertThrows(OdontologoException.class, () -> dao.cambiarEstado(1, false)).motivo());
        var orden = inOrder(tx, em, update);
        orden.verify(tx).begin();
        orden.verify(em).find(Odontologo.class, 1, LockModeType.PESSIMISTIC_WRITE);
        orden.verify(update).executeUpdate();
        orden.verify(tx).rollback();
        orden.verify(em).close();
        verify(tx, never()).commit();
    }
}

