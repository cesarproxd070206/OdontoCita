package com.odontocita.service;

import com.odontocita.dao.HorarioOdontologoDao;
import com.odontocita.model.HorarioOdontologoData.*;
import com.odontocita.model.HorarioOdontologoException;
import static com.odontocita.model.HorarioOdontologoException.Motivo.*;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class HorarioOdontologoServiceTest {
    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1, "admin", Role.ADMIN);
    private static final AuthenticatedUser RECEPCION = new AuthenticatedUser(2, "recepcion", Role.RECEPCION);
    private static final AuthenticatedUser ODONTOLOGO = new AuthenticatedUser(3, "odontologo", Role.ODONTOLOGO);
    private final HorarioOdontologoDao dao = mock(HorarioOdontologoDao.class);
    private final HorarioOdontologoService service = new HorarioOdontologoService(dao);

    @Test
    void scopesReadsAndRejectsNonAdminWrites() {
        service.listar(RECEPCION, 1, true);
        service.consultar(ODONTOLOGO, 7);
        service.profesionalesElegibles(ODONTOLOGO);
        when(dao.listar(1, 3, null)).thenReturn(List.of(bloque(1, 8, 10, true)));
        var semana = service.semanal(ODONTOLOGO, 1, null);
        assertEquals(7, semana.size());
        assertEquals(1, semana.getFirst().bloques().size());
        assertTrue(semana.getLast().bloques().isEmpty());
        verify(dao).listar(1, null, true);
        verify(dao).consultar(7, 3);
        verify(dao).profesionalesElegibles(3);
        for (var user : List.of(RECEPCION, ODONTOLOGO)) {
            falla(NO_AUTORIZADO, () -> service.registrar(user, 1, franja(8, 10)));
            falla(NO_AUTORIZADO, () -> service.editar(user, 1, 7, franja(8, 10)));
            falla(NO_AUTORIZADO, () -> service.cambiarEstado(user, 1, 7, false));
        }
        verify(dao, never()).guardar(anyInt(), any(), any(), any(), any());
    }

    @Test
    void rejectsInvalidDaysAndTimes() {
        for (var franja : List.of(new Franja(0, hora(8), hora(10)), new Franja(8, hora(8), hora(10)),
                new Franja(1, null, hora(10)), franja(10, 10), franja(11, 10),
                new Franja(1, hora(8).plusNanos(1), hora(10)))) {
            falla(FRANJA_INVALIDA, () -> service.registrar(ADMIN, 1, franja));
        }
        verifyNoInteractions(dao);
    }

    @Test
    void rejectsDuplicateAndOverlappingIntervalsButAllowsAdjacentBlocks() {
        validar(null, bloque(0, 8, 12, true), List.of(bloque(1, 8, 12, true)), List.of());
        falla(DUPLICADO, () -> service.registrar(ADMIN, 1, franja(8, 12)));
        validar(null, bloque(0, 8, 12, true), List.of(bloque(1, 8, 12, false)), List.of());
        assertEquals(1, falla(REACTIVAR_EXISTENTE, () -> service.registrar(ADMIN, 1, franja(8, 12))).bloqueExistente());
        for (var otro : List.of(bloque(1, 11, 15, true), bloque(1, 9, 10, true), bloque(1, 7, 13, true))) {
            validar(null, bloque(0, 8, 12, true), List.of(otro), List.of());
            falla(SOLAPAMIENTO, () -> service.registrar(ADMIN, 1, franja(8, 12)));
        }
        validar(null, bloque(0, 8, 12, true), List.of(bloque(1, 6, 8, true), bloque(2, 12, 14, true)), List.of());
        assertEquals(7, service.registrar(ADMIN, 1, franja(8, 12)));
    }

    @Test
    void rejectsLostCoverageAcrossAdjacentBlocksAndIgnoresExistingGaps() {
        var anterior = bloque(1, 8, 12, true);
        var antesCubierta = cita(31, 9, 11);
        var yaFuera = cita(32, 7, 9);
        validar(anterior, bloque(1, 8, 10, true), List.of(bloque(2, 10, 12, true)), List.of(antesCubierta, yaFuera));
        var error = falla(CITAS_PROTEGIDAS, () -> service.editar(ADMIN, 1, 1, franja(8, 10)));
        assertEquals(List.of(antesCubierta), error.citasAfectadas());
        validar(anterior, bloque(1, 9, 11, true), List.of(), List.of(antesCubierta, yaFuera));
        service.editar(ADMIN, 1, 1, franja(9, 11));
        validar(anterior, bloque(1, 8, 12, false), List.of(bloque(2, 8, 12, true)), List.of(antesCubierta));
        service.cambiarEstado(ADMIN, 1, 1, false);
    }

    private void validar(Bloque anterior, Bloque nuevo, List<Bloque> otros, List<CitaProtegida> citas) {
        doAnswer(call -> {
            call.getArgument(4, HorarioOdontologoDao.ValidarCambio.class).aceptar(anterior, nuevo, otros, citas);
            return 7;
        }).when(dao).guardar(eq(1), any(), any(), any(), any());
    }

    private static HorarioOdontologoException falla(HorarioOdontologoException.Motivo motivo, Runnable accion) {
        var error = assertThrows(HorarioOdontologoException.class, accion::run);
        assertEquals(motivo, error.motivo());
        return error;
    }

    private static Franja franja(int inicio, int fin) { return new Franja(1, hora(inicio), hora(fin)); }
    private static LocalTime hora(int h) { return LocalTime.of(h, 0); }
    private static Bloque bloque(int id, int inicio, int fin, boolean activo) {
        return new Bloque(id, 1, (byte) 1, hora(inicio), hora(fin), activo);
    }
    private static CitaProtegida cita(int id, int inicio, int fin) {
        return new CitaProtegida(id, LocalDate.of(2026, 11, 9), hora(inicio), hora(fin));
    }
}

