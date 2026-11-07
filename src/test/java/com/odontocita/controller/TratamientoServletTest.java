package com.odontocita.controller;

import com.odontocita.dao.TratamientoDao;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import com.odontocita.security.WebSession;
import com.odontocita.service.TratamientoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;

class TratamientoServletTest {

    private final TratamientoDao dao = mock(TratamientoDao.class);
    private final TratamientoServlet servlet = new TratamientoServlet(new TratamientoService(dao));
    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final HttpServletResponse response = mock(HttpServletResponse.class);
    private final HttpSession session = mock(HttpSession.class);

    @Test
    void rejectsDirectRequestsFromNonAdmin() throws Exception {
        signIn(Role.RECEPCION);
        servlet.doGet(request, response);
        servlet.doPost(request, response);
        verify(response, times(2)).sendError(403);
        verifyNoInteractions(dao);
    }

    @Test
    void rejectsAdminPostWithoutCsrf() throws Exception {
        signIn(Role.ADMIN);
        servlet.doPost(request, response);
        verify(response).sendError(403);
        verifyNoInteractions(dao);
    }

    @Test
    void registersWithValidCsrfAndRedirectsToCatalog() throws Exception {
        signIn(Role.ADMIN);
        when(request.getContextPath()).thenReturn("/odonto");
        param("csrf", "test-token");
        param("accion", "registrar");
        param("nombre", "Control");
        param("precio", "25.00");
        servlet.doPost(request, response);
        verify(dao).guardar(null, "Control", null, new BigDecimal("25.00"));
        verify(response).sendRedirect("/odonto/tratamientos", 303);
    }

    private void signIn(Role role) {
        var user = new AuthenticatedUser(1, "fixture", role);
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(WebSession.class.getName() + ".user")).thenReturn(user);
        when(session.getAttribute(WebSession.class.getName() + ".csrf")).thenReturn("test-token");
    }

    private void param(String name, String value) {
        when(request.getParameterValues(name)).thenReturn(new String[]{value});
    }
}
