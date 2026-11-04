package com.odontocita.dao;

import com.odontocita.model.Cita;
import com.odontocita.model.HorarioOdontologo;
import com.odontocita.model.Odontologo;
import com.odontocita.model.Paciente;
import com.odontocita.model.Usuario;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CitaDaoTest {

    private static final LocalDate TUESDAY = LocalDate.of(2026, 11, 3);
    private final EntityManagerFactory factory = mock(EntityManagerFactory.class);
    private final EntityManager em = mock(EntityManager.class);
    private final EntityTransaction tx = mock(EntityTransaction.class);
    private final CitaDao dao = new CitaDao(() -> factory);

    CitaDaoTest() {
        when(factory.createEntityManager()).thenReturn(em);
        when(em.getTransaction()).thenReturn(tx);
        when(tx.isActive()).thenReturn(true);
    }

    @Test
    void locksDentistThenPatientBeforeReadingBothAgendasAndInserting() {
        var queries = setupAgenda(7, 2);
        var creator = new Usuario();
        when(em.getReference(Usuario.class, 19)).thenReturn(creator);
        doAnswer(call -> {
            var appointment = call.getArgument(0, Cita.class);
            assertSame(creator, appointment.getCreadoPor());
            var field = Cita.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(appointment, 31);
            return null;
        }).when(em).persist(any(Cita.class));

        assertEquals(31, dao.reserve(null, 2, 7, TUESDAY, LocalTime.of(9, 0), LocalTime.of(10, 0),
                null, 19, reservation -> assertTrue(reservation.agenda().patientActive())));

        var order = inOrder(tx, em, queries.booked());
        order.verify(tx).begin();
        order.verify(em).find(Odontologo.class, 7, LockModeType.PESSIMISTIC_WRITE);
        order.verify(em).find(Paciente.class, 2, LockModeType.PESSIMISTIC_WRITE);
        order.verify(em).createQuery(contains("c.odontologo.id = :dentist or c.paciente.id = :patient"), eq(Object[].class));
        order.verify(queries.booked()).getResultList();
        order.verify(em).persist(any(Cita.class));
        order.verify(tx).commit();
        verify(queries.windows()).setParameter("day", (byte) 2);
        verify(queries.booked()).setParameter("status", Cita.Estado.PROGRAMADA);
    }

    @Test
    void locksAndRechecksExistingAppointmentAndExcludesItsId() {
        var queries = setupAgenda(7, 2);
        var appointment = mock(Cita.class);
        var dentist = em.find(Odontologo.class, 7, LockModeType.PESSIMISTIC_WRITE);
        var patient = em.find(Paciente.class, 2, LockModeType.PESSIMISTIC_WRITE);
        when(appointment.getOdontologo()).thenReturn(dentist);
        when(appointment.getPaciente()).thenReturn(patient);
        when(appointment.getId()).thenReturn(4);
        when(appointment.getEstado()).thenReturn(Cita.Estado.PROGRAMADA);
        when(em.find(Cita.class, 4, LockModeType.PESSIMISTIC_WRITE)).thenReturn(appointment);

        assertEquals(4, dao.reserve(4, 8, 9, TUESDAY, LocalTime.of(9, 0), LocalTime.of(10, 0), null, 19,
                reservation -> assertEquals(Cita.Estado.PROGRAMADA, reservation.status())));
        verify(queries.booked()).setParameter("exclude", 4);
        verify(appointment).setFecha(TUESDAY);
        verify(appointment, never()).setCreadoPor(any());
        verify(appointment, never()).setOdontologo(any());
        verify(appointment, never()).setPaciente(any());
        verify(em, never()).persist(any());
        verify(tx).commit();
    }

    @Test
    void cancelsInPlaceAndRollsBackRejectedTransition() {
        var appointment = new Cita();
        when(em.find(Cita.class, 4, LockModeType.PESSIMISTIC_WRITE)).thenReturn(appointment);
        dao.cancel(4, status -> assertEquals(Cita.Estado.PROGRAMADA, status));
        assertEquals(Cita.Estado.CANCELADA, appointment.getEstado());

        assertThrows(IllegalArgumentException.class, () -> dao.cancel(4, status -> {
            throw new IllegalArgumentException();
        }));
        verify(em, never()).remove(any());
        verify(tx).commit();
        verify(tx).rollback();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void concurrentRequestsRecheckBookingsAfterSharedResourceLock(boolean sameDentist) throws Exception {
        var secondManager = mock(EntityManager.class);
        var secondTransaction = mock(EntityTransaction.class);
        when(factory.createEntityManager()).thenReturn(em, secondManager);
        when(secondManager.getTransaction()).thenReturn(secondTransaction);
        when(secondTransaction.isActive()).thenReturn(true);
        var lock = new ReentrantLock();
        var firstPersisted = new CountDownLatch(1);
        var secondTrying = new CountDownLatch(1);
        var committed = new AtomicBoolean();
        var start = LocalTime.of(9, 0);
        var end = LocalTime.of(10, 0);
        int secondDentist = sameDentist ? 7 : 8;
        int secondPatient = sameDentist ? 3 : 2;
        concurrentAgenda(em, 7, 2, sameDentist, lock, new CountDownLatch(0), committed, start, end);
        concurrentAgenda(secondManager, secondDentist, secondPatient, sameDentist, lock, secondTrying, committed, start, end);
        when(em.getReference(Usuario.class, 19)).thenReturn(new Usuario());
        doAnswer(call -> {
            var field = Cita.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(call.getArgument(0), 31);
            firstPersisted.countDown();
            return null;
        }).when(em).persist(any(Cita.class));
        doAnswer(call -> {
            boolean arrived = secondTrying.await(5, TimeUnit.SECONDS);
            if (arrived) {
                committed.set(true);
                lock.unlock();
            }
            assertTrue(arrived);
            return null;
        }).when(tx).commit();
        doAnswer(call -> { lock.unlock(); return null; }).when(tx).rollback();
        doAnswer(call -> { lock.unlock(); return null; }).when(secondTransaction).rollback();

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = executor.submit(() -> dao.reserve(null, 2, 7, TUESDAY, start, end, null, 19,
                    reservation -> assertTrue(reservation.agenda().booked().isEmpty())));
            assertTrue(firstPersisted.await(5, TimeUnit.SECONDS));
            var second = executor.submit(() -> assertThrows(IllegalArgumentException.class,
                    () -> dao.reserve(null, secondPatient, secondDentist, TUESDAY, start, end, null, 19,
                            reservation -> {
                                assertEquals(List.of(new CitaDao.Interval(start, end)), reservation.agenda().booked());
                                throw new IllegalArgumentException("Intervalo ocupado");
                            })));
            assertEquals(31, first.get(6, TimeUnit.SECONDS));
            second.get(6, TimeUnit.SECONDS);
        }
        verify(secondManager, never()).persist(any());
        verify(secondTransaction).rollback();
    }

    @SuppressWarnings("unchecked")
    private void concurrentAgenda(EntityManager manager, int dentistId, int patientId, boolean sameDentist,
            ReentrantLock lock, CountDownLatch trying, AtomicBoolean committed, LocalTime start, LocalTime end)
            throws InterruptedException {
        var dentist = mock(Odontologo.class);
        var patient = mock(Paciente.class);
        when(dentist.getId()).thenReturn(dentistId);
        when(patient.getId()).thenReturn(patientId);
        when(manager.find(Odontologo.class, dentistId, LockModeType.PESSIMISTIC_WRITE)).thenAnswer(call -> {
            if (sameDentist) {
                trying.countDown();
                assertTrue(lock.tryLock(6, TimeUnit.SECONDS));
            }
            return dentist;
        });
        when(manager.find(Paciente.class, patientId, LockModeType.PESSIMISTIC_WRITE)).thenAnswer(call -> {
            if (!sameDentist) {
                trying.countDown();
                assertTrue(lock.tryLock(6, TimeUnit.SECONDS));
            }
            return patient;
        });
        TypedQuery<HorarioOdontologo> windows = mock(TypedQuery.class, RETURNS_SELF);
        TypedQuery<Object[]> booked = mock(TypedQuery.class, RETURNS_SELF);
        when(manager.createQuery(anyString(), eq(HorarioOdontologo.class))).thenReturn(windows);
        when(manager.createQuery(anyString(), eq(Object[].class))).thenReturn(booked);
        when(windows.getResultList()).thenReturn(List.of());
        when(booked.getResultList()).thenAnswer(call -> {
            assertTrue(lock.isHeldByCurrentThread());
            return committed.get() ? List.<Object[]>of(new Object[]{start, end}) : List.of();
        });
    }

    @SuppressWarnings("unchecked")
    private Queries setupAgenda(int dentistId, int patientId) {
        var dentist = mock(Odontologo.class);
        var patient = mock(Paciente.class);
        when(dentist.getId()).thenReturn(dentistId);
        when(patient.getId()).thenReturn(patientId);
        when(dentist.getActivo()).thenReturn(true);
        when(patient.getActivo()).thenReturn(true);
        when(em.find(Odontologo.class, dentistId, LockModeType.PESSIMISTIC_WRITE)).thenReturn(dentist);
        when(em.find(Paciente.class, patientId, LockModeType.PESSIMISTIC_WRITE)).thenReturn(patient);
        TypedQuery<HorarioOdontologo> windows = mock(TypedQuery.class, RETURNS_SELF);
        TypedQuery<Object[]> booked = mock(TypedQuery.class, RETURNS_SELF);
        when(em.createQuery(anyString(), eq(HorarioOdontologo.class))).thenReturn(windows);
        when(em.createQuery(anyString(), eq(Object[].class))).thenReturn(booked);
        when(windows.getResultList()).thenReturn(List.of());
        when(booked.getResultList()).thenReturn(List.of());
        return new Queries(windows, booked);
    }

    private record Queries(TypedQuery<HorarioOdontologo> windows, TypedQuery<Object[]> booked) {}
}
