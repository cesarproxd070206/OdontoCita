package com.odontocita.service;

import com.odontocita.dao.CitaDao;
import com.odontocita.dao.CitaDao.Agenda;
import com.odontocita.dao.CitaDao.Interval;
import com.odontocita.dao.CitaDao.Reservation;
import com.odontocita.model.Cita.Estado;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CitaServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 3);
    private static final AuthenticatedUser RECEPTION = new AuthenticatedUser(2, "recepcion", Role.RECEPCION);
    private static final AuthenticatedUser DENTIST = new AuthenticatedUser(3, "dentista", Role.ODONTOLOGO);
    private final CitaDao dao = mock(CitaDao.class);
    private final CitaService service = new CitaService(dao,
            Clock.fixed(Instant.parse("2026-11-03T13:30:00Z"), ZoneId.of("America/Lima")));

    @Test
    void limitsDentistReadsToItsUserAndDeniesWrites() {
        service.find(DENTIST, 4);
        service.choices(DENTIST, false);
        service.search(DENTIST, TODAY, 2, 7, Estado.PROGRAMADA, 2);
        verify(dao).find(4, 3);
        verify(dao).choices(false, 3);
        verify(dao).search(TODAY, 2, 7, Estado.PROGRAMADA, 3, 10, 11);
        assertThrows(SecurityException.class, () -> service.cancel(DENTIST, 4));
        assertThrows(SecurityException.class, () -> service.save(DENTIST, null, 2, 7, TODAY, time("09:00"), time("10:00"), ""));
        verifyNoMoreInteractions(dao);
    }

    @Test
    void rejectsPastTimeAndInvalidIntervalBeforePersistence() {
        assertThrows(IllegalArgumentException.class, () -> save(null, TODAY.minusDays(1), "10:00", "11:00"));
        assertThrows(IllegalArgumentException.class, () -> save(null, TODAY, "08:00", "09:00"));
        assertThrows(IllegalArgumentException.class, () -> save(null, TODAY, "11:00", "10:00"));
        verifyNoInteractions(dao);
    }

    @Test
    void allowsConsecutiveAppointmentsAndRejectsOverlapAndOutsideHours() {
        stubReservation(Estado.PROGRAMADA, new Agenda(true, true, List.of(interval("08:00", "13:00")),
                List.of(interval("10:00", "11:00"))));
        assertEquals(4, save(null, TODAY, "09:00", "10:00"));
        assertEquals(4, save(4, TODAY, "11:00", "12:00"));
        assertThrows(IllegalArgumentException.class, () -> save(null, TODAY, "09:30", "10:30"));
        assertThrows(IllegalArgumentException.class, () -> save(null, TODAY, "12:30", "13:30"));
    }

    @Test
    void rejectsInactivePeopleAndOnlyAllowsScheduledChanges() {
        var active = List.of(interval("08:00", "13:00"));
        stubReservation(Estado.PROGRAMADA, new Agenda(false, true, active, List.of()));
        assertThrows(IllegalArgumentException.class, () -> save(null, TODAY, "09:00", "10:00"));
        stubReservation(Estado.PROGRAMADA, new Agenda(true, false, active, List.of()));
        assertThrows(IllegalArgumentException.class, () -> save(null, TODAY, "09:00", "10:00"));
        stubReservation(Estado.ATENDIDA, new Agenda(true, true, active, List.of()));
        assertThrows(IllegalArgumentException.class, () -> save(4, TODAY, "09:00", "10:00"));

        doAnswer(call -> {
            call.<Consumer<Estado>>getArgument(1).accept(Estado.CANCELADA);
            return null;
        }).when(dao).cancel(eq(4), any());
        assertThrows(IllegalArgumentException.class, () -> service.cancel(RECEPTION, 4));
    }

    @Test
    void availabilitySubtractsBookingsAndElapsedTime() {
        when(dao.preview(7, 2, TODAY)).thenReturn(new Agenda(true, true,
                List.of(interval("08:00", "13:00"), interval("15:00", "17:00")),
                List.of(interval("09:00", "10:00"), interval("09:30", "11:00"), interval("12:00", "16:00"))));
        assertEquals(List.of(interval("08:30", "09:00"), interval("11:00", "12:00"), interval("16:00", "17:00")),
                service.availability(RECEPTION, 7, 2, TODAY));
    }

    private int save(Integer id, LocalDate date, String start, String end) {
        return service.save(RECEPTION, id, 2, 7, date, time(start), time(end), "");
    }

    private void stubReservation(Estado status, Agenda agenda) {
        doAnswer(call -> {
            call.<Consumer<Reservation>>getArgument(8).accept(new Reservation(status, agenda));
            return 4;
        }).when(dao).reserve(nullable(Integer.class), eq(2), eq(7), eq(TODAY), any(), any(), isNull(),
                eq(RECEPTION.id()), any());
    }

    private static Interval interval(String start, String end) {
        return new Interval(time(start), time(end));
    }

    private static LocalTime time(String value) {
        return LocalTime.parse(value);
    }
}
