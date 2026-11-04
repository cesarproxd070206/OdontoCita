package com.odontocita.controller;

import com.odontocita.dao.CitaDao;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import com.odontocita.security.WebSession;
import com.odontocita.service.CitaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.Clock;
import java.util.HashMap;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CitaServletTest {

    private final CitaDao dao = mock(CitaDao.class);
    private final CitaServlet servlet = new CitaServlet(new CitaService(dao, Clock.systemUTC()));
    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final HttpServletResponse response = mock(HttpServletResponse.class);

    @Test
    void rejectsDentistWritesEvenWithValidCsrf() throws Exception {
        login(Role.ODONTOLOGO, true);
        servlet.doPost(request, response);
        verify(response).sendError(403);
        verifyNoInteractions(dao);
    }

    @Test
    void rejectsAdminPostWithoutCsrf() throws Exception {
        login(Role.ADMIN, false);
        servlet.doPost(request, response);
        verify(response).sendError(403);
        verifyNoInteractions(dao);
    }

    @Test
    void acceptsCancellationOnlyThroughPost() throws Exception {
        login(Role.RECEPCION, true);
        when(request.getParameter("accion")).thenReturn("cancelar");
        when(request.getParameter("id")).thenReturn("5");
        when(request.getParameter("vista")).thenReturn("cancelar");
        servlet.doGet(request, response);
        verify(response).sendError(404);
        verifyNoInteractions(dao);
        servlet.doPost(request, response);
        verify(dao).cancel(eq(5), any());
        verify(response).sendRedirect("/OdontoCita/citas?vista=detalle&id=5", 303);
    }

    private void login(Role role, boolean validToken) {
        var session = mock(HttpSession.class);
        var attributes = new HashMap<String, Object>();
        when(session.getAttribute(anyString())).thenAnswer(call -> attributes.get(call.getArgument(0)));
        doAnswer(call -> { attributes.put(call.getArgument(0), call.getArgument(1)); return null; })
                .when(session).setAttribute(anyString(), any());
        when(request.getContextPath()).thenReturn("/OdontoCita");
        when(request.getSession(true)).thenReturn(session);
        WebSession.signIn(request, new AuthenticatedUser(3, "sintetico", role));
        when(request.getSession(false)).thenReturn(session);
        if (validToken) {
            var token = WebSession.csrfToken(session);
            when(request.getParameterValues("csrf")).thenReturn(new String[]{token});
        }
    }
}
