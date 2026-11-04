package com.odontocita.dao;

import com.odontocita.model.Paciente;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.TypedQuery;
import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PacienteDaoTest {

    private final EntityManager em = mock(EntityManager.class);
    private final EntityManagerFactory factory = mock(EntityManagerFactory.class);
    private final PacienteDao dao = new PacienteDao(() -> factory);

    PacienteDaoTest() {
        when(factory.createEntityManager()).thenReturn(em);
    }

    @Test
    @SuppressWarnings("unchecked")
    void listsAndSearchesWithBoundParametersAndStablePagination() {
        TypedQuery<Paciente> query = mock(TypedQuery.class);
        var patient = new Paciente();
        when(em.createQuery(anyString(), eq(Paciente.class))).thenReturn(query);
        when(query.setFirstResult(anyInt())).thenReturn(query);
        when(query.setMaxResults(11)).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(patient));

        assertEquals(List.of(patient), dao.search("", 0, 11));
        assertEquals(List.of(patient), dao.search("70000001", 0, 11));
        assertEquals(List.of(patient), dao.search("Paredes_%", 10, 11));

        verify(em, times(3)).createQuery(endsWith("order by p.apellidos, p.nombres, p.id"), eq(Paciente.class));
        verify(em).createQuery(contains("p.dni = :term"), eq(Paciente.class));
        verify(em).createQuery(contains("p.apellidos) like :term escape '!'"), eq(Paciente.class));
        verify(query).setParameter("term", "70000001");
        verify(query).setParameter("term", "%Paredes!_!%%");
        verify(query).setFirstResult(10);
        verify(em, times(3)).close();
    }

    @Test
    void registersPatientAndCommits() {
        var tx = setupTransaction(null);
        doAnswer(invocation -> {
            var patient = invocation.getArgument(0, Paciente.class);
            assertEquals("70000007", patient.getDni());
            var id = Paciente.class.getDeclaredField("id");
            id.setAccessible(true);
            id.set(patient, 7);
            return null;
        }).when(em).persist(any(Paciente.class));

        assertEquals(7, dao.save(null, "70000007", p -> p.setDni("70000007")));
        verify(tx).commit();
        verify(em).close();
    }

    @Test
    void editsManagedPatientAndAllowsItsCurrentDni() {
        var tx = setupTransaction(3);
        var patient = mock(Paciente.class);
        when(patient.getId()).thenReturn(3);
        when(em.find(Paciente.class, 3, LockModeType.PESSIMISTIC_WRITE)).thenReturn(patient);

        assertEquals(3, dao.save(3, "70000007", p -> p.setNombres("Editado")));
        verify(patient).setNombres("Editado");
        verify(em, never()).persist(any());
        verify(tx).commit();
    }

    @Test
    void rejectsMissingAndDuplicatePatientsAndRollsBack() {
        var tx = setupTransaction(3);
        assertThrows(NoSuchElementException.class, () -> dao.find(8));
        assertThrows(NoSuchElementException.class, () -> dao.save(8, "70000007", p -> fail()));
        assertThrows(PacienteDao.DuplicateDniException.class, () -> dao.save(null, "70000007", p -> fail()));
        verify(tx, times(2)).rollback();
        verify(tx, never()).commit();
    }

    @Test
    void rollsBackAndClosesWhenCommitFails() {
        var tx = setupTransaction(null);
        doThrow(new PersistenceException()).when(tx).commit();
        assertThrows(PersistenceException.class, () -> dao.save(null, "70000007", p -> {}));
        verify(tx).rollback();
        verify(em).close();
    }

    @Test
    void translatesUniqueConstraintFailureAfterConcurrentInsert() {
        var tx = setupTransaction(null);
        doThrow(new ConstraintViolationException("DNI duplicado", new SQLException("Duplicado", "23000", 1062),
                "dni")).when(em).persist(any(Paciente.class));
        assertThrows(PacienteDao.DuplicateDniException.class, () -> dao.save(null, "70000007", p -> {}));
        verify(tx).rollback();
        verify(tx, never()).commit();
    }

    @SuppressWarnings("unchecked")
    private EntityTransaction setupTransaction(Integer existingId) {
        var tx = mock(EntityTransaction.class);
        TypedQuery<Integer> query = mock(TypedQuery.class);
        when(em.getTransaction()).thenReturn(tx);
        when(tx.isActive()).thenReturn(true);
        when(em.createQuery(contains("p.dni = :dni"), eq(Integer.class))).thenReturn(query);
        when(query.setParameter("dni", "70000007")).thenReturn(query);
        when(query.getSingleResultOrNull()).thenReturn(existingId);
        return tx;
    }
}
