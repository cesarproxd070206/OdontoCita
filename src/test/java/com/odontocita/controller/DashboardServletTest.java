package com.odontocita.controller;

import com.odontocita.dao.DashboardDao;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import com.odontocita.security.WebSession;
import com.odontocita.service.DashboardService;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DashboardServletTest {

    private final DashboardDao dao = mock(DashboardDao.class);
    private final DashboardServlet servlet = new DashboardServlet(new DashboardService(dao,
            Clock.fixed(Instant.parse("2026-11-03T14:00:00Z"), ZoneOffset.UTC)));
    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final HttpServletResponse response = mock(HttpServletResponse.class);

    @Test
    void deniesAnonymousRequestBeforeReadingData() throws Exception {
        servlet.doGet(request, response);
        verify(response).sendError(401);
        verifyNoInteractions(dao);
    }

    @Test
    void rendersRecoverableErrorWithoutPublishingFalseCountsOrWriteActions() throws Exception {
        var session = mock(HttpSession.class);
        var attrs = new HashMap<String, Object>();
        when(session.getAttribute(anyString())).thenAnswer(call -> attrs.get(call.getArgument(0)));
        doAnswer(call -> { attrs.put(call.getArgument(0), call.getArgument(1)); return null; })
                .when(session).setAttribute(anyString(), any());
        when(request.getSession(true)).thenReturn(session);
        WebSession.signIn(request, new AuthenticatedUser(17, "dentista", Role.ODONTOLOGO));
        when(request.getSession(false)).thenReturn(session);
        var dispatcher = mock(RequestDispatcher.class);
        when(request.getRequestDispatcher("/WEB-INF/views/dashboard.jsp")).thenReturn(dispatcher);
        var cutoff = LocalDateTime.of(2026, 11, 3, 9, 0);
        when(dao.read(17, cutoff.toLocalDate(), cutoff)).thenThrow(new PersistenceException("private diagnostic"));

        servlet.doGet(request, response);

        verify(response).setStatus(503);
        verify(request).setAttribute("canWrite", false);
        verify(request, never()).setAttribute(eq("overview"), any());
        verify(dispatcher).forward(request, response);
    }
}
