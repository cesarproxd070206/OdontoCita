package com.odontocita.controller;

import com.odontocita.dao.InvitacionPacienteDao;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import com.odontocita.security.WebSession;
import com.odontocita.service.InvitacionPacienteService;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InvitacionPacienteWebTest {

    private final InvitacionPacienteDao dao = mock(InvitacionPacienteDao.class);
    private final InvitacionPacienteService service = new InvitacionPacienteService(dao);
    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final HttpServletResponse response = mock(HttpServletResponse.class);
    private final HttpSession session = mock(HttpSession.class);
    private final String csrf = UUID.randomUUID().toString();

    @BeforeEach
    void preparar() {
        when(request.getSession()).thenReturn(session);
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(WebSession.class.getName() + ".csrf")).thenReturn(csrf);
        when(request.getRequestDispatcher(anyString())).thenReturn(mock(RequestDispatcher.class));
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"ADMIN"}, mode = EnumSource.Mode.EXCLUDE)
    void onlyAdminCanConsultIssueOrRevoke(Role role) throws Exception {
        var user = new AuthenticatedUser(2, "fixture", role);
        when(session.getAttribute(WebSession.class.getName() + ".user")).thenReturn(user);
        when(request.getParameterValues("csrf")).thenReturn(new String[]{csrf});
        var servlet = new InvitacionPacienteServlet(service);
        servlet.doGet(request, response);
        servlet.doPost(request, response);
        verify(response, times(2)).sendError(403);
        assertThrows(SecurityException.class, () -> service.consultar(user, 1));
        assertThrows(SecurityException.class, () -> service.emitir(user, 1));
        assertThrows(SecurityException.class, () -> service.revocar(user, 1, 1));
        verifyNoInteractions(dao);
    }

    @Test
    void adminCannotIssueWithoutCsrfOrInPersonVerification() throws Exception {
        when(session.getAttribute(WebSession.class.getName() + ".user"))
                .thenReturn(new AuthenticatedUser(1, "fixture", Role.ADMIN));
        var servlet = new InvitacionPacienteServlet(service);
        servlet.doPost(request, response);
        verify(response).sendError(403);

        when(request.getParameterValues("csrf")).thenReturn(new String[]{csrf});
        when(request.getParameter("paciente")).thenReturn("1");
        when(request.getParameter("accion")).thenReturn("emitir");
        when(dao.consultar(1)).thenReturn(new InvitacionPacienteDao.Ficha(1, "Paciente de prueba", true, false, null, "Sin invitación"));
        servlet.doPost(request, response);
        verify(response).setStatus(422);
        verify(dao).consultar(1);
        verifyNoMoreInteractions(dao);
    }

    @Test
    void activationRejectsMissingCsrfAndLimitsAttempts() throws Exception {
        var servlet = new ActivacionPacienteServlet(service);
        servlet.doPost(request, response);
        verify(response).sendError(403);
        when(request.getParameterValues("csrf")).thenReturn(new String[]{csrf});
        when(request.getParameter("codigo")).thenReturn("incorrecto");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        for (int i = 0; i < 11; i++) servlet.doPost(request, response);
        verify(response, times(10)).setStatus(422);
        verify(response).setStatus(429);
        verifyNoInteractions(dao);
    }

    @Test
    void passwordValidationRejectsShortMismatchedAndOversizedPasswords() {
        var codigo = "a".repeat(43);
        var password = UUID.randomUUID().toString();
        assertEquals(InvitacionPacienteService.Resultado.PASSWORD_INVALIDA,
                service.activar(codigo, "paciente", "corta", "corta"));
        assertEquals(InvitacionPacienteService.Resultado.PASSWORD_INVALIDA,
                service.activar(codigo, "paciente", password, password + "x"));
        var oversized = "á".repeat(37);
        assertEquals(InvitacionPacienteService.Resultado.PASSWORD_INVALIDA,
                service.activar(codigo, "paciente", oversized, oversized));
        verifyNoInteractions(dao);
    }
}
