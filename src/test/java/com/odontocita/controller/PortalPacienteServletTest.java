package com.odontocita.controller;

import com.odontocita.filter.AuthenticationFilter;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import com.odontocita.security.WebSession;
import jakarta.servlet.FilterChain;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.Optional;
import java.util.function.IntFunction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import static org.mockito.Mockito.*;

class PortalPacienteServletTest {

    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final HttpServletResponse response = mock(HttpServletResponse.class);
    private final HttpSession session = mock(HttpSession.class);

    @Test
    void resolvesNameFromSessionAndIgnoresPatientIdParameter() throws Exception {
        iniciarSesion(Role.PACIENTE);
        when(request.getParameter("paciente")).thenReturn("99");
        var dispatcher = mock(RequestDispatcher.class);
        when(request.getRequestDispatcher("/WEB-INF/views/portal/dashboard.jsp")).thenReturn(dispatcher);
        var servlet = new PortalPacienteServlet(id -> id == 7 ? Optional.of("Paciente de prueba") : Optional.empty());

        servlet.doGet(request, response);

        verify(request, never()).getParameter(anyString());
        verify(request).setAttribute("patientName", "Paciente de prueba");
        verify(response).setHeader("Cache-Control", "no-store");
        verify(dispatcher).forward(request, response);
    }

    @Test
    void deniesAndInvalidatesPatientSessionWhenLinkIsNoLongerActive() throws Exception {
        iniciarSesion(Role.PACIENTE);
        new PortalPacienteServlet(id -> Optional.empty()).doGet(request, response);

        verify(session).invalidate();
        verify(response).sendError(eq(403), anyString());
        verify(request, never()).getRequestDispatcher(anyString());
    }

    @Test
    void anonymousRequestsCannotReachPortal() throws Exception {
        when(request.getContextPath()).thenReturn("/OdontoCita");
        when(request.getServletPath()).thenReturn("/portal");
        when(request.getMethod()).thenReturn("GET");
        when(request.getHeader("Accept")).thenReturn("text/html");
        var chain = mock(FilterChain.class);

        new AuthenticationFilter().doFilter(request, response, chain);
        new PortalPacienteServlet(this::lookupMustNotRun).doGet(request, response);

        verify(response).sendRedirect("/OdontoCita/login");
        verify(response).sendError(401);
        verifyNoInteractions(chain);
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void filterAllowsOnlyPatientRoleToEnterPortal(Role role) throws Exception {
        iniciarSesion(role);
        when(request.getServletPath()).thenReturn("/portal");
        when(request.getMethod()).thenReturn("GET");
        var chain = mock(FilterChain.class);
        new AuthenticationFilter().doFilter(request, response, chain);

        if (role == Role.PACIENTE) {
            verify(chain).doFilter(request, response);
        } else {
            verifyNoInteractions(chain);
            verify(response).setStatus(403);
            new PortalPacienteServlet(this::lookupMustNotRun).doGet(request, response);
            verify(response).sendError(403);
        }
    }

    private void iniciarSesion(Role role) {
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(WebSession.class.getName() + ".user"))
                .thenReturn(new AuthenticatedUser(7, "fixture", role));
    }

    private Optional<String> lookupMustNotRun(int id) {
        throw new AssertionError("No debe consultar fichas para esta sesión");
    }
}
