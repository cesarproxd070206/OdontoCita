package com.odontocita.service;

import com.odontocita.dao.DashboardDao;
import com.odontocita.model.Cita;
import com.odontocita.model.Odontologo;
import com.odontocita.model.Paciente;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DashboardServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 3);
    private static final LocalDateTime CUTOFF = TODAY.plusDays(1).atStartOfDay();
    private final DashboardDao dao = mock(DashboardDao.class);
    private final DashboardService service = new DashboardService(dao,
            Clock.fixed(Instant.parse("2026-11-04T04:59:59.500Z"), ZoneOffset.UTC));

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"ADMIN", "RECEPCION"})
    void staffReadsGeneralOverviewAndShowsLimaDate(Role role) {
        when(dao.read(null, TODAY, CUTOFF)).thenReturn(new DashboardDao.Snapshot(0, 0, 0, 0, List.of(), List.of()));
        assertEquals("martes 3 de noviembre de 2026", service.currentDate());
        var overview = service.load(new AuthenticatedUser(9, "operador", role));
        assertEquals(0, overview.activePatients());
        assertTrue(overview.upcoming().isEmpty());
        assertTrue(overview.activity().isEmpty());
        verify(dao).read(null, TODAY, CUTOFF);
    }

    @Test
    void dentistReadsScopedOverviewAndMapsRealAppointmentFields() {
        var patient = new Paciente();
        patient.setNombres("Ana");
        patient.setApellidos("Prueba");
        var dentist = new Odontologo();
        dentist.setNombres("Alba");
        dentist.setApellidos("Dentista");
        var cita = mock(Cita.class);
        when(cita.getId()).thenReturn(41);
        when(cita.getPaciente()).thenReturn(patient);
        when(cita.getOdontologo()).thenReturn(dentist);
        when(cita.getFecha()).thenReturn(TODAY.plusDays(1));
        when(cita.getHoraInicio()).thenReturn(TODAY.atTime(9, 0).toLocalTime());
        when(cita.getHoraFin()).thenReturn(TODAY.atTime(9, 30).toLocalTime());
        when(cita.getEstado()).thenReturn(Cita.Estado.PROGRAMADA);
        when(cita.getCreadoEn()).thenReturn(TODAY.atTime(8, 30));
        when(dao.read(17, TODAY, CUTOFF)).thenReturn(new DashboardDao.Snapshot(1, 0, 1, 0, List.of(cita), List.of(cita)));

        var overview = service.load(new AuthenticatedUser(17, "dentista", Role.ODONTOLOGO));
        assertEquals(1, overview.activePatients());
        assertEquals("Ana Prueba", overview.upcoming().getFirst().patient());
        assertEquals("Alba Dentista", overview.upcoming().getFirst().dentist());
        assertEquals("PROGRAMADA", overview.upcoming().getFirst().status());
        assertEquals("09:30", overview.upcoming().getFirst().end());
        assertEquals(41, overview.activity().getFirst().id());
        verify(dao).read(17, TODAY, CUTOFF);
    }
}
