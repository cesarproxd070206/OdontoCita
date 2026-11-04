package com.odontocita.controller;

import com.odontocita.dao.PacienteDao;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import com.odontocita.security.WebSession;
import com.odontocita.service.PacienteService;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.HashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PacienteServletTest {

    private final PacienteDao dao = mock(PacienteDao.class);
    private final PacienteServlet servlet = new PacienteServlet(new PacienteService(dao));
    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final HttpServletResponse response = mock(HttpServletResponse.class);
    private final HttpSession session = mock(HttpSession.class);
    private final RequestDispatcher dispatcher = mock(RequestDispatcher.class);

    @BeforeEach
    void setUp() {
        var attributes = new HashMap<String, Object>();
        var requestAttributes = new HashMap<String, Object>();
        when(request.getContextPath()).thenReturn("/OdontoCita");
        when(request.getSession(true)).thenReturn(session);
        when(request.getRequestDispatcher(anyString())).thenReturn(dispatcher);
        when(session.getAttribute(anyString())).thenAnswer(call -> attributes.get(call.getArgument(0)));
        when(request.getAttribute(anyString())).thenAnswer(call -> requestAttributes.get(call.getArgument(0)));
        doAnswer(call -> { attributes.put(call.getArgument(0), call.getArgument(1)); return null; })
                .when(session).setAttribute(anyString(), any());
        doAnswer(call -> { requestAttributes.put(call.getArgument(0), call.getArgument(1)); return null; })
                .when(request).setAttribute(anyString(), any());
    }

    @Test
    void dentistCanListButCannotOpenEditFormOrPost() throws Exception {
        signIn(Role.ODONTOLOGO);
        servlet.doGet(request, response);
        verify(dao).search("", 0, 11);
        when(request.getParameter("vista")).thenReturn("editar");
        servlet.doGet(request, response);
        servlet.doPost(request, response);
        verify(response, times(2)).sendError(403);
        verifyNoMoreInteractions(dao);
    }

    @Test
    void rejectsPostWithoutValidCsrfAndNeverWritesOnGet() throws Exception {
        signIn(Role.ADMIN);
        servlet.doPost(request, response);
        verify(response).sendError(403);
        when(request.getParameter("vista")).thenReturn("nuevo");
        servlet.doGet(request, response);
        verify(dispatcher).forward(request, response);
        verifyNoInteractions(dao);
    }

    @Test
    void receptionistCanPostValidFormAndIsRedirectedToDetail() throws Exception {
        signIn(Role.RECEPCION);
        String token = WebSession.csrfToken(session);
        when(request.getParameterValues("csrf")).thenReturn(new String[]{token});
        when(request.getParameter("dni")).thenReturn("70000007");
        when(request.getParameter("nombres")).thenReturn("Ana");
        when(request.getParameter("apellidos")).thenReturn("Prueba");
        when(dao.save(isNull(), eq("70000007"), any())).thenReturn(7);
        servlet.doPost(request, response);
        verify(response).sendRedirect("/OdontoCita/pacientes?vista=detalle&id=7", 303);
    }

    private void signIn(Role role) {
        WebSession.signIn(request, new AuthenticatedUser(1, "sintetico", role));
        when(request.getSession(false)).thenReturn(session);
    }
}
