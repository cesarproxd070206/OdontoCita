package com.odontocita.dao;

import com.odontocita.model.Cita;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.TypedQuery;
import java.time.LocalDateTime;
import java.util.List;
import org.hibernate.FlushMode;
import org.hibernate.Session;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DashboardDaoTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 3, 9, 30);
    private final EntityManagerFactory factory = mock(EntityManagerFactory.class);
    private final EntityManager em = mock(EntityManager.class);
    private final EntityTransaction tx = mock(EntityTransaction.class);
    private final Session session = mock(Session.class);
    private final DashboardDao dao = new DashboardDao(() -> factory);

    DashboardDaoTest() {
        when(factory.createEntityManager()).thenReturn(em);
        when(em.unwrap(Session.class)).thenReturn(session);
        when(em.getTransaction()).thenReturn(tx);
    }

    @Test
    @SuppressWarnings("unchecked")
    void scopesEveryQueryToDentistAndLimitsListsInReadOnlySession() {
        TypedQuery<Long> patients = mock(TypedQuery.class, RETURNS_SELF);
        TypedQuery<Object[]> counts = mock(TypedQuery.class, RETURNS_SELF);
        TypedQuery<Cita> upcoming = mock(TypedQuery.class, RETURNS_SELF);
        TypedQuery<Cita> activity = mock(TypedQuery.class, RETURNS_SELF);
        when(em.createQuery(contains("where c.paciente = p and c.odontologo.usuario.id = :owner"),
                eq(Long.class))).thenReturn(patients);
        when(em.createQuery(contains("c.odontologo.usuario.id = :owner"), eq(Object[].class))).thenReturn(counts);
        when(em.createQuery(contains("order by c.fecha, c.horaInicio, c.id"), eq(Cita.class))).thenReturn(upcoming);
        when(em.createQuery(contains("order by c.creadoEn desc, c.id desc"), eq(Cita.class))).thenReturn(activity);
        when(patients.getSingleResult()).thenReturn(2L);
        when(counts.getSingleResult()).thenReturn(new Object[]{1L, 2L, 3L});
        when(upcoming.getResultList()).thenReturn(List.of());
        when(activity.getResultList()).thenReturn(List.of());

        assertEquals(new DashboardDao.Snapshot(2, 1, 2, 3, List.of(), List.of()),
                dao.read(17, NOW.toLocalDate(), NOW));

        verify(em).createQuery(argThat(hql -> hql.contains("c.odontologo.usuario.id = :owner")
                && hql.contains("order by c.fecha, c.horaInicio, c.id")), eq(Cita.class));
        verify(em).createQuery(argThat(hql -> hql.contains("c.odontologo.usuario.id = :owner")
                && hql.contains("order by c.creadoEn desc, c.id desc")), eq(Cita.class));
        verify(patients).setParameter("owner", 17);
        verify(counts).setParameter("owner", 17);
        verify(upcoming).setParameter("owner", 17);
        verify(activity).setParameter("owner", 17);
        verify(counts).setParameter("cancelled", Cita.Estado.CANCELADA);
        verify(upcoming).setParameter("scheduled", Cita.Estado.PROGRAMADA);
        verify(upcoming).setParameter("cutoffTime", NOW.toLocalTime());
        verify(upcoming).setMaxResults(5);
        verify(activity).setMaxResults(4);
        verify(session).setDefaultReadOnly(true);
        verify(session).setHibernateFlushMode(FlushMode.MANUAL);
        verify(tx).commit();
        verify(em, never()).persist(any());
        verify(em).close();
    }

    @Test
    void rollsBackAndClosesWhenReadFails() {
        when(tx.isActive()).thenReturn(true);
        when(em.createQuery(anyString(), eq(Long.class))).thenThrow(new PersistenceException());

        assertThrows(PersistenceException.class, () -> dao.read(null, NOW.toLocalDate(), NOW));

        verify(tx).rollback();
        verify(tx, never()).commit();
        verify(em).close();
    }
}
