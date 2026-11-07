package com.odontocita.controller;

import com.odontocita.filter.AuthenticationFilter;
import com.odontocita.model.Rol;
import com.odontocita.model.Usuario;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.PasswordHashes;
import com.odontocita.security.Role;
import com.odontocita.security.WebSession;
import com.odontocita.service.AuthenticationService;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.HashMap;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AuthWebTest {

    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final HttpServletResponse response = mock(HttpServletResponse.class);
    private final HttpSession anonymousSession = mock(HttpSession.class);
    private final HttpSession authenticatedSession = mock(HttpSession.class);
    private final ServletContext context = mock(ServletContext.class);
    private final HashMap<String, Object> anonymousAttributes = new HashMap<>();
    private final HashMap<String, Object> authenticatedAttributes = new HashMap<>();

    @BeforeEach
    void setUp() {
        when(request.getContextPath()).thenReturn("/OdontoCita");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        when(request.getSession(false)).thenReturn(anonymousSession);
        when(request.getSession(true)).thenReturn(authenticatedSession);
        when(request.getSession()).thenReturn(anonymousSession);
        var dispatcher = mock(RequestDispatcher.class);
        when(request.getRequestDispatcher(anyString())).thenReturn(dispatcher);
        storeAttributes(anonymousSession, anonymousAttributes);
        storeAttributes(authenticatedSession, authenticatedAttributes);
    }

    @Test
    void loginReplacesAnonymousSessionAndStoresOnlyIdentityWithoutLoggingSecrets() throws Exception {
        var servlet = prepareValidLogin();
        servlet.doPost(request, response);

        var order = inOrder(anonymousSession, request);
        order.verify(anonymousSession).invalidate();
        order.verify(request).getSession(true);
        assertAuthenticatedSession();
    }

    @Test
    void loginCreatesNewSessionWhenPreviousSessionDisappearsAfterCsrfValidation() throws Exception {
        var servlet = prepareValidLogin();
        when(request.getSession(false)).thenReturn(anonymousSession, anonymousSession, null);

        servlet.doPost(request, response);

        verify(anonymousSession, never()).invalidate();
        verify(request).getSession(true);
        assertAuthenticatedSession();
    }

    @Test
    void loginWithoutSessionAtCsrfValidationIsForbidden() throws Exception {
        var servlet = prepareValidLogin();
        when(request.getSession(false)).thenReturn(null);

        servlet.doPost(request, response);

        verify(response).sendError(HttpServletResponse.SC_FORBIDDEN);
        verify(request, never()).getSession(true);
    }

    private LoginServlet prepareValidLogin() throws Exception {
        return prepareValidLogin(Role.ADMIN);
    }

    private LoginServlet prepareValidLogin(Role accountRole) throws Exception {
        String password = UUID.randomUUID().toString();
        String hash = PasswordHashes.generate(password);
        var role = new Rol();
        role.setCodigo(accountRole.name());
        var user = mock(Usuario.class);
        when(user.getId()).thenReturn(5);
        when(user.getUsername()).thenReturn("sintetico");
        when(user.getPasswordHash()).thenReturn(hash);
        when(user.getActivo()).thenReturn(true);
        when(user.getRol()).thenReturn(role);
        var servlet = login(new AuthenticationService(name -> Optional.of(user), id -> id == 5));
        submitToken(anonymousSession);
        when(request.getParameter("username")).thenReturn("sintetico");
        when(request.getParameter("password")).thenReturn(password);

        return servlet;
    }

    private void assertAuthenticatedSession() throws Exception {
        String anonymousToken = WebSession.csrfToken(anonymousSession);
        assertEquals(2, authenticatedAttributes.size());
        assertTrue(authenticatedAttributes.containsValue(new AuthenticatedUser(5, "sintetico", Role.ADMIN)));
        String authenticatedToken = WebSession.csrfToken(authenticatedSession);
        assertNotEquals(anonymousToken, authenticatedToken);
        assertTrue(authenticatedAttributes.containsValue(authenticatedToken));
        verify(response).sendRedirect("/OdontoCita/dashboard", HttpServletResponse.SC_SEE_OTHER);
        verifyNoInteractions(context);
    }

    @Test
    void patientLoginRedirectsToPortalAndCreatesPatientSession() throws Exception {
        prepareValidLogin(Role.PACIENTE).doPost(request, response);
        verify(response).sendRedirect("/OdontoCita/portal", HttpServletResponse.SC_SEE_OTHER);
        assertTrue(authenticatedAttributes.containsValue(new AuthenticatedUser(5, "sintetico", Role.PACIENTE)));
    }

    @Test
    void invalidCsrfBlocksLoginAndLogout() throws Exception {
        var servlet = login(new AuthenticationService(name -> fail("No debe consultar usuarios"), id -> false));
        WebSession.csrfToken(anonymousSession);
        when(request.getParameterValues("csrf")).thenReturn(new String[]{"incorrecto"});

        servlet.doPost(request, response);
        new LogoutServlet().doPost(request, response);

        verify(response, times(2)).sendError(HttpServletResponse.SC_FORBIDDEN);
        verify(anonymousSession, never()).invalidate();
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void logoutInvalidatesAuthenticatedSession(Role role) throws Exception {
        authenticateSession(role);
        when(request.getServletPath()).thenReturn("/logout");
        when(request.getMethod()).thenReturn("POST");
        var chain = mock(FilterChain.class);
        new AuthenticationFilter().doFilter(request, response, chain);
        verify(chain).doFilter(request, response);
        var logout = new LogoutServlet();
        logout.doPost(request, response);
        verify(response).sendError(HttpServletResponse.SC_FORBIDDEN);
        verify(authenticatedSession, never()).invalidate();
        submitToken(authenticatedSession);

        logout.doPost(request, response);

        verify(authenticatedSession).invalidate();
        verify(response).sendRedirect("/OdontoCita/login", HttpServletResponse.SC_SEE_OTHER);
    }

    @Test
    void protectedHtmlRedirectsButApiGetsUnauthorized() throws Exception {
        var chain = mock(FilterChain.class);
        var filter = new AuthenticationFilter();
        when(request.getMethod()).thenReturn("GET");
        when(request.getServletPath()).thenReturn("/dashboard", "/api/private");
        when(request.getHeader("Accept")).thenReturn("text/html");

        filter.doFilter(request, response, chain);
        filter.doFilter(request, response, chain);

        verify(response).sendRedirect("/OdontoCita/login");
        verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        verifyNoInteractions(chain);
    }

    @Test
    void authorizedRoleReachesDashboardButUnregisteredRouteIsDenied() throws Exception {
        var chain = mock(FilterChain.class);
        var filter = new AuthenticationFilter();
        authenticateSession(Role.RECEPCION);
        when(request.getMethod()).thenReturn("GET");
        when(request.getServletPath()).thenReturn("/dashboard", "/privado");

        filter.doFilter(request, response, chain);
        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verify(response).setStatus(HttpServletResponse.SC_FORBIDDEN);
        verify(response, times(2)).setHeader("Cache-Control", "no-store");
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void internalRoutesKeepTheirExistingStaffPermissions(Role role) throws Exception {
        var chain = mock(FilterChain.class);
        var filter = new AuthenticationFilter();
        authenticateSession(role);
        for (String method : new String[]{"GET", "POST"}) {
            for (String path : new String[]{"/dashboard", "/pacientes", "/citas", "/atenciones",
                    "/odontologos", "/horarios"}) {
                when(request.getMethod()).thenReturn(method);
                when(request.getServletPath()).thenReturn(path);
                filter.doFilter(request, response, chain);
            }
        }
        if (role == Role.PACIENTE) {
            verifyNoInteractions(chain);
            verify(response, times(12)).setStatus(HttpServletResponse.SC_FORBIDDEN);
        } else {
            verify(chain, times(12)).doFilter(request, response);
            verify(response, never()).setStatus(HttpServletResponse.SC_FORBIDDEN);
        }
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void treatmentRouteAllowsOnlyAdminForReadsAndWrites(Role role) throws Exception {
        var chain = mock(FilterChain.class);
        var filter = new AuthenticationFilter();
        authenticateSession(role);
        when(request.getServletPath()).thenReturn("/tratamientos");
        when(request.getMethod()).thenReturn("GET", "POST");

        filter.doFilter(request, response, chain);
        filter.doFilter(request, response, chain);

        if (role == Role.ADMIN) {
            verify(chain, times(2)).doFilter(request, response);
            verify(response, never()).setStatus(HttpServletResponse.SC_FORBIDDEN);
        } else {
            verifyNoInteractions(chain);
            verify(response, times(2)).setStatus(HttpServletResponse.SC_FORBIDDEN);
        }
    }

    @Test
    void persistenceFailureLogsOnlyGenericMessage() throws Exception {
        String secret = UUID.randomUUID().toString();
        var servlet = login(new AuthenticationService(name -> {
            throw new PersistenceException(secret);
        }, id -> false));
        submitToken(anonymousSession);
        when(request.getParameter("username")).thenReturn("sintetico");
        when(request.getParameter("password")).thenReturn(secret);

        servlet.doPost(request, response);

        verify(context).log("OdontoCita: el servicio de autenticación no está disponible.");
        verifyNoMoreInteractions(context);
        verify(response).setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        assertTrue(authenticatedAttributes.isEmpty());
    }

    private LoginServlet login(AuthenticationService service) throws Exception {
        var config = mock(ServletConfig.class);
        when(config.getServletContext()).thenReturn(context);
        var servlet = new LoginServlet(service);
        servlet.init(config);
        return servlet;
    }

    private void authenticateSession(Role role) {
        WebSession.signIn(request, new AuthenticatedUser(1, "sintetico", role));
        when(request.getSession(false)).thenReturn(authenticatedSession);
    }

    private void submitToken(HttpSession session) {
        String token = WebSession.csrfToken(session);
        when(request.getParameterValues("csrf")).thenReturn(new String[]{token});
    }

    private void storeAttributes(HttpSession session, HashMap<String, Object> attributes) {
        when(session.getAttribute(anyString())).thenAnswer(call -> attributes.get(call.getArgument(0)));
        doAnswer(call -> {
            attributes.put(call.getArgument(0), call.getArgument(1));
            return null;
        }).when(session).setAttribute(anyString(), any());
    }
}
