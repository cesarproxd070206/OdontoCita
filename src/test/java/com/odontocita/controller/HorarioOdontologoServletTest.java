package com.odontocita.controller;

import com.odontocita.dao.HorarioOdontologoDao;
import com.odontocita.model.HorarioOdontologoData.*;
import com.odontocita.model.HorarioOdontologoException;
import static com.odontocita.model.HorarioOdontologoException.Motivo.*;
import com.odontocita.model.OdontologoData.Opcion;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import com.odontocita.security.WebSession;
import com.odontocita.service.HorarioOdontologoService;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class HorarioOdontologoServletTest {
    private static final Franja FRANJA = new Franja(1, LocalTime.of(8, 0), LocalTime.NOON);
    private static final Bloque BLOQUE = new Bloque(7, 1, (byte) 1, FRANJA.inicio(), FRANJA.fin(), true);
    private static final Opcion PROFESIONAL = new Opcion(1, "Profesional");
    private final HorarioOdontologoDao dao = mock(HorarioOdontologoDao.class);
    private final HorarioOdontologoServlet servlet = new HorarioOdontologoServlet(new HorarioOdontologoService(dao));
    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final HttpServletResponse response = mock(HttpServletResponse.class);
    private final HttpSession session = mock(HttpSession.class);
    private final RequestDispatcher dispatcher = mock(RequestDispatcher.class);

    HorarioOdontologoServletTest() {
        when(request.getRequestDispatcher(anyString())).thenReturn(dispatcher);
        when(request.getContextPath()).thenReturn("/OdontoCita");
        when(dao.profesionales(null, false)).thenReturn(List.of(PROFESIONAL, new Opcion(2, "Otro")));
        when(dao.profesionales(3, false)).thenReturn(List.of(PROFESIONAL));
    }

    @Test
    void readsWeeklySchedulesForEachRoleAndRejectsForeignParameters() throws Exception {
        for (Role role : List.of(Role.ADMIN, Role.RECEPCION, Role.ODONTOLOGO)) {
            login(role);
            servlet.doGet(request, response);
        }
        verify(dao, times(2)).listar(1, null, null);
        verify(dao).listar(1, 3, null);
        verify(request, times(3)).setAttribute(eq("semana"), argThat(v -> v instanceof List<?> l && l.size() == 7));
        verify(request, times(2)).setAttribute("showSelector", true);
        verify(request).setAttribute("showSelector", false);
        param("odontologo", "2");
        servlet.doGet(request, response);
        verify(response).sendError(eq(404), anyString());
        verify(dao, never()).listar(eq(2), any(), any());
        param("vista", "detalle");
        param("id", "8");
        servlet.doGet(request, response);
        verify(dao).consultar(8, 3);
        verify(response, times(2)).sendError(eq(404), anyString());
    }

    @Test
    void detailUsesScopedProjectionAndFormsArePrivateToAdmin() throws Exception {
        login(Role.RECEPCION);
        param("vista", "detalle");
        param("id", "7");
        when(dao.consultar(7, null)).thenReturn(Optional.of(BLOQUE));
        servlet.doGet(request, response);
        verify(request).setAttribute("bloque", BLOQUE);
        param("vista", "nuevo");
        servlet.doGet(request, response);
        servlet.doPost(request, response);
        login(Role.ADMIN);
        servlet.doPost(request, response);
        verify(response, times(3)).sendError(403);
        servlet.doGet(request, response);
        verify(dao).profesionalesElegibles(null);
    }

    @Test
    void writesUseServiceAndRedirectWithoutAcceptingOwnerOnEditOrState() throws Exception {
        post("registrar");
        when(dao.guardar(eq(1), isNull(), eq(FRANJA), eq(true), any())).thenReturn(7);
        servlet.doPost(request, response);
        when(dao.consultar(7, null)).thenReturn(Optional.of(BLOQUE));
        param("odontologo", "999");
        param("accion", "editar");
        servlet.doPost(request, response);
        verify(dao).guardar(eq(1), eq(7), eq(FRANJA), isNull(), any());
        param("accion", "estado");
        param("activo", "false");
        servlet.doPost(request, response);
        verify(dao).guardar(eq(1), eq(7), isNull(), eq(false), any());
        param("activo", "true");
        servlet.doPost(request, response);
        verify(dao).guardar(eq(1), eq(7), isNull(), eq(true), any());
        verify(response, times(4)).sendRedirect("/OdontoCita/horarios?vista=detalle&id=7", 303);
    }

    @Test
    void redisplaysInputWithValidationDuplicateAndOverlapErrors() throws Exception {
        post("registrar");
        param("dia", "8");
        servlet.doPost(request, response);
        verify(response).setStatus(422);
        verify(request).setAttribute("franja", new Franja(8, FRANJA.inicio(), FRANJA.fin()));
        param("dia", "1");
        when(dao.guardar(eq(1), isNull(), eq(FRANJA), eq(true), any()))
                .thenThrow(new HorarioOdontologoException(DUPLICADO))
                .thenThrow(new HorarioOdontologoException(SOLAPAMIENTO));
        servlet.doPost(request, response);
        servlet.doPost(request, response);
        verify(response, times(2)).setStatus(409);
        verify(request, times(2)).setAttribute("franja", FRANJA);
        verify(request, times(3)).setAttribute("selected", 1);
    }

    @Test
    void coverageConflictReturnsOnlyOperationalAppointmentAndPreservesBlock() throws Exception {
        post("estado");
        param("activo", "false");
        when(dao.consultar(7, null)).thenReturn(Optional.of(BLOQUE));
        var citas = List.of(new CitaProtegida(21, LocalDate.of(2026, 11, 9), FRANJA.inicio(), FRANJA.fin()));
        when(dao.guardar(eq(1), eq(7), isNull(), eq(false), any()))
                .thenThrow(new HorarioOdontologoException(CITAS_PROTEGIDAS, null, citas));
        servlet.doPost(request, response);
        verify(response).setStatus(409);
        verify(request).setAttribute("citasAfectadas", citas);
        verify(request).setAttribute("bloque", BLOQUE);
        verify(response, never()).sendRedirect(anyString(), anyInt());
    }

    @Test
    void malformedRequestsAndUnexpectedErrorsReturnSafeResponses() throws Exception {
        post("registrar");
        param("inicio", "invalid");
        servlet.doPost(request, response);
        verify(response).sendError(eq(400), anyString());
        param("inicio", "08:00");
        when(dao.guardar(eq(1), isNull(), eq(FRANJA), eq(true), any()))
                .thenThrow(new HorarioOdontologoException(PERSISTENCIA, new IllegalStateException("SQL interno")));
        servlet.doPost(request, response);
        verify(response).sendError(500, "No se pudo completar la operación.");
    }

    private void login(Role role) {
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(WebSession.class.getName() + ".user"))
                .thenReturn(new AuthenticatedUser(3, "fixture", role));
        when(session.getAttribute(WebSession.class.getName() + ".csrf")).thenReturn("token");
    }

    private void post(String action) {
        login(Role.ADMIN);
        param("csrf", "token");
        param("accion", action);
        param("id", "7");
        param("odontologo", "1");
        param("dia", "1");
        param("inicio", "08:00");
        param("fin", "12:00");
    }

    private void param(String name, String value) {
        when(request.getParameterValues(name)).thenReturn(new String[]{value});
    }
}

