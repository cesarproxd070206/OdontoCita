package com.odontocita.service;

import com.odontocita.dao.OdontologoDao;
import com.odontocita.model.OdontologoData.*;
import com.odontocita.model.OdontologoException;
import static com.odontocita.model.OdontologoException.Motivo.*;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OdontologoServiceTest {
    private final OdontologoDao dao = mock(OdontologoDao.class);
    private final OdontologoService service = new OdontologoService(dao);
    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1, "admin", Role.ADMIN);
    private static final AuthenticatedUser RECEPCION = new AuthenticatedUser(2, "recepcion", Role.RECEPCION);
    private static final AuthenticatedUser PROFESIONAL = new AuthenticatedUser(3, "profesional", Role.ODONTOLOGO);
    private static final Datos DATOS = new Datos("Ana", "Torres", "COP-A", 1);

    @Test
    void scopesProfessionalDetailsAndDeniesDirectory() {
        service.consultar(PROFESIONAL, 7);
        verify(dao).consultar(7, 3);
        assertEquals(NO_AUTORIZADO, assertThrows(OdontologoException.class,
                () -> service.listar(PROFESIONAL, "", null, null, 1)).motivo());
    }

    @Test
    void receptionCanReadButOnlyAdminCanWriteOrSeeAccounts() {
        service.consultar(RECEPCION, 7);
        service.listar(RECEPCION, " Torres ", 1, true, 2);
        verify(dao).consultar(7, null);
        verify(dao).listar("Torres", 1, true, 20, 21);
        for (var usuario : java.util.List.of(RECEPCION, PROFESIONAL)) {
            for (Runnable operacion : java.util.List.<Runnable>of(
                    () -> service.registrar(usuario, new Registro(DATOS, 3)),
                    () -> service.editar(usuario, 7, DATOS),
                    () -> service.cambiarEstado(usuario, 7, false),
                    () -> service.cuentasElegibles(usuario))) {
                assertEquals(NO_AUTORIZADO, assertThrows(OdontologoException.class, operacion::run).motivo());
            }
        }
        verifyNoMoreInteractions(dao);
    }

    @Test
    void validatesRequiredFieldsAndSqlLengthsAndAcceptsTextualCop() {
        for (var datos : java.util.List.of(new Datos("", "Torres", "COP-A", 1),
                new Datos("Ana", "a".repeat(81), "COP-A", 1), new Datos("Ana", "Torres", "x".repeat(21), 1))) {
            assertEquals(DATOS_INVALIDOS, assertThrows(OdontologoException.class,
                    () -> service.registrar(ADMIN, new Registro(datos, 3))).motivo());
        }
        verifyNoInteractions(dao);
        service.registrar(ADMIN, new Registro(new Datos(" Ana ", "Torres", " COP-A ", 1), 3));
        verify(dao).registrar(new Registro(DATOS, 3));
    }
}

