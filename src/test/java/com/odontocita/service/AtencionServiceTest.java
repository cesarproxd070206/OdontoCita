package com.odontocita.service;

import com.odontocita.dao.AtencionDao;
import com.odontocita.model.AtencionData.*;
import com.odontocita.model.AtencionException;
import static com.odontocita.model.AtencionException.Motivo.*;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AtencionServiceTest {

    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1, "admin", Role.ADMIN);
    private static final AuthenticatedUser RECEPCION = new AuthenticatedUser(2, "recepcion", Role.RECEPCION);
    private static final AuthenticatedUser ODONTOLOGO = new AuthenticatedUser(3, "profesional", Role.ODONTOLOGO);
    private static final Programacion HORARIO = new Programacion(LocalDate.of(2026, 1, 1),
            LocalTime.of(8, 0), LocalTime.of(9, 0));
    private final AtencionDao dao = mock(AtencionDao.class);
    private final AtencionService service = new AtencionService(dao);

    @Test
    void appliesRoleAndOwnerToEveryRead() {
        for (var usuario : List.of(ADMIN, RECEPCION, ODONTOLOGO)) {
            service.listar(usuario, 5, 10);
            assertEquals(Optional.empty(), service.consultar(usuario, 12));
        }
        verify(dao, times(2)).listar(null, 5, 10);
        verify(dao).listar(3, 5, 10);
        verify(dao).consultar(12, null, true);
        verify(dao).consultar(12, null, false);
        verify(dao).consultar(12, 3, true);
        service.citasElegibles(ODONTOLOGO, 0, 10);
        service.tratamientosActivos(ODONTOLOGO);
        verify(dao).citasElegibles(3, 0, 10);
        verify(dao).tratamientosActivos();
    }

    @Test
    void deniesRegistrationAndFormDataToAdministrativeRoles() {
        for (var usuario : List.of(ADMIN, RECEPCION)) {
            assertEquals(NO_AUTORIZADO, assertThrows(AtencionException.class,
                    () -> service.registrar(usuario, registro(List.of(new Linea(1, 1))))).motivo());
            assertEquals(NO_AUTORIZADO, assertThrows(AtencionException.class,
                    () -> service.citasElegibles(usuario, 0, 10)).motivo());
            assertEquals(NO_AUTORIZADO, assertThrows(AtencionException.class,
                    () -> service.tratamientosActivos(usuario)).motivo());
        }
        verifyNoInteractions(dao);
    }

    @Test
    void rejectsInvalidInputBeforeStartingPersistence() {
        validar(TRATAMIENTOS_REQUERIDOS, registro(List.of()));
        validar(CANTIDAD_INVALIDA, registro(List.of(new Linea(1, 0))));
        validar(TRATAMIENTO_REPETIDO, registro(List.of(new Linea(1, 1), new Linea(1, 2))));
        validar(TRATAMIENTO_NO_DISPONIBLE, registro(List.of(new Linea(0, 1))));
        validar(OBSERVACIONES_LARGAS, new Registro(1, HORARIO, "a".repeat(501), List.of(new Linea(1, 1))));
        validar(PROGRAMACION_CAMBIADA, new Registro(1, null, null, List.of(new Linea(1, 1))));
        verifyNoInteractions(dao);
    }

    @Test
    void calculatesExactlyFromPersistedPrices() {
        when(dao.registrar(eq(3), any(), any())).thenAnswer(call -> {
            Function<List<BigDecimal>, BigDecimal> calculate = call.getArgument(2);
            assertEquals(new BigDecimal("90.00"), calculate.apply(List.of(new BigDecimal("40"), new BigDecimal("25.00"))));
            return 9;
        });
        assertEquals(9, service.registrar(ODONTOLOGO, registro(List.of(new Linea(1, 1), new Linea(4, 2)))));
    }

    @Test
    void rejectsInvalidPricesAndOverflow() {
        for (String price : List.of("99999999.99", "0.001", "-1.00")) {
            doAnswer(call -> {
                Function<List<BigDecimal>, BigDecimal> calculate = call.getArgument(2);
                return calculate.apply(List.of(new BigDecimal(price)));
            }).when(dao).registrar(eq(3), any(), any());
            validar(IMPORTE_INVALIDO, registro(List.of(new Linea(1, Integer.MAX_VALUE))));
        }
    }

    private void validar(AtencionException.Motivo motivo, Registro registro) {
        assertEquals(motivo, assertThrows(AtencionException.class,
                () -> service.registrar(ODONTOLOGO, registro)).motivo());
    }

    private static Registro registro(List<Linea> lineas) {
        return new Registro(1, HORARIO, null, lineas);
    }
}

