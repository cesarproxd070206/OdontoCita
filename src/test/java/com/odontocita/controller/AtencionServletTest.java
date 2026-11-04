package com.odontocita.controller;

import com.odontocita.dao.AtencionDao;
import com.odontocita.model.Atencion;
import com.odontocita.model.AtencionData.*;
import com.odontocita.model.AtencionException;
import static com.odontocita.model.AtencionException.Motivo.*;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import com.odontocita.security.WebSession;
import com.odontocita.service.AtencionService;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AtencionServletTest {

    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1, "admin", Role.ADMIN);
    private static final AuthenticatedUser RECEPCION = new AuthenticatedUser(2, "recepcion", Role.RECEPCION);
    private static final AuthenticatedUser ODONTOLOGO = new AuthenticatedUser(3, "profesional", Role.ODONTOLOGO);
    private static final String SNAPSHOT = "12|2026-11-04|09:00|09:30";
    private static final Programacion PROGRAMACION = new Programacion(LocalDate.of(2026, 11, 4),
            LocalTime.of(9, 0), LocalTime.of(9, 30));
    private static final Resumen RESUMEN = new Resumen(8, "Paciente", "Odontólogo",
            LocalDateTime.of(2026, 11, 4, 9, 30), new BigDecimal("40.00"), Atencion.EstadoPago.PENDIENTE);
    private final AtencionDao dao = mock(AtencionDao.class);
    private final AtencionServlet servlet = new AtencionServlet(new AtencionService(dao));
    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final HttpServletResponse response = mock(HttpServletResponse.class);
    private final HttpSession session = mock(HttpSession.class);
    private final RequestDispatcher dispatcher = mock(RequestDispatcher.class);

    AtencionServletTest() {
        when(request.getRequestDispatcher(anyString())).thenReturn(dispatcher);
        when(request.getContextPath()).thenReturn("/OdontoCita");
    }

    @Test
    void rejectsAnonymousRequests() throws Exception {
        servlet.doGet(request, response);
        servlet.doPost(request, response);
        verify(response, times(2)).sendError(401);
        verifyNoInteractions(dao);
    }

    @Test
    void paginatesForEachAuthenticatedRole() throws Exception {
        for (var role : List.of(ADMIN, RECEPCION, ODONTOLOGO)) {
            authenticate(role);
            param("pagina", "2");
            when(dao.listar(role == ODONTOLOGO ? role.id() : null, 20, 21)).thenReturn(Collections.nCopies(21, RESUMEN));
            servlet.doGet(request, response);

        }
        verify(dao, times(2)).listar(null, 20, 21);
        verify(dao).listar(3, 20, 21);
        verify(request, times(3)).setAttribute("atenciones", Collections.nCopies(20, RESUMEN));
        verify(request, times(3)).setAttribute("hasNext", true);
        verify(dispatcher, times(3)).forward(request, response);
    }

    @Test
    void receptionReceivesOnlyOperationalProjection() throws Exception {
        authenticate(RECEPCION);
        param("vista", "detalle");
        param("id", "8");
        when(dao.consultar(8, null, false)).thenReturn(Optional.of(RESUMEN));
        servlet.doGet(request, response);
        verify(request).setAttribute("resumen", RESUMEN);
        verify(request, never()).setAttribute(eq("clinica"), any());
        verify(request).getRequestDispatcher("/WEB-INF/views/atenciones/detalle.jsp");
    }

    @Test
    void directAccessOutsideScopeIsNotFound() throws Exception {
        authenticate(ODONTOLOGO);
        param("vista", "detalle");
        param("id", "8");
        when(dao.consultar(8, 3, true)).thenReturn(Optional.empty());
        servlet.doGet(request, response);
        verify(response).sendError(eq(404), anyString());
        verifyNoInteractions(dispatcher);
    }

    @Test
    void onlyDentistCanOpenRegistrationOrPost() throws Exception {
        param("vista", "nuevo");
        for (var role : List.of(ADMIN, RECEPCION)) {
            authenticate(role);
            servlet.doGet(request, response);
            servlet.doPost(request, response);
        }
        verify(response, times(4)).sendError(403);
        verifyNoInteractions(dao);
        authenticate(ODONTOLOGO);
        servlet.doGet(request, response);
        verify(dao).citasElegibles(3, 0, 21);
        verify(dao).tratamientosActivos();
    }

    @Test
    void rejectsMissingCsrfAndMalformedParameters() throws Exception {
        authenticate(ODONTOLOGO);
        servlet.doPost(request, response);
        verify(response).sendError(403);
        validPost();
        param("cantidad", "1", "2");
        servlet.doPost(request, response);
        param("vista", "detalle");
        param("id", "0");
        servlet.doGet(request, response);
        verify(response, times(2)).sendError(eq(400), anyString());
        verifyNoInteractions(dao);
    }

    @Test
    void redirectsAfterRegistrationWithConfirmedScheduleAndServerIdentity() throws Exception {
        validPost();
        param("tratamiento", "4", "6");
        param("cantidad", "2", "");
        param("odontologo", "999");
        param("precio", "0");
        param("total", "0");
        when(dao.registrar(eq(3), eq(registro()), any())).thenReturn(8);
        servlet.doPost(request, response);
        verify(dao).registrar(eq(3), eq(registro()), any());
        verify(response).sendRedirect("/OdontoCita/atenciones?vista=detalle&id=8", 303);
        verifyNoInteractions(dispatcher);
    }

    @Test
    void preservesInputForCorrectableErrorsAndRequiresReselectionOnConflict() throws Exception {
        validPost();
        when(dao.registrar(eq(3), eq(registro()), any())).thenThrow(new AtencionException(TRATAMIENTO_NO_DISPONIBLE))
                .thenThrow(new AtencionException(PROGRAMACION_CAMBIADA));
        servlet.doPost(request, response);
        servlet.doPost(request, response);
        verify(response).setStatus(422);
        verify(response).setStatus(409);
        verify(request, times(2)).setAttribute("registro", registro());
        verify(request).setAttribute("selectedCita", SNAPSHOT);
        verify(request).setAttribute("selectedCita", "");
        verify(request).setAttribute("requiresRefresh", true);
        verify(dispatcher, times(2)).forward(request, response);
    }

    @Test
    void hidesInternalFailuresAndMapsDeniedOrMissingAppointments() throws Exception {
        validPost();
        when(dao.registrar(eq(3), eq(registro()), any()))
                .thenThrow(new AtencionException(PERSISTENCIA, new IllegalStateException("internal SQL")))
                .thenThrow(new IllegalStateException("internal SQL"))
                .thenThrow(new AtencionException(NO_AUTORIZADO))
                .thenThrow(new AtencionException(CITA_INEXISTENTE));
        for (int i = 0; i < 4; i++) {
            servlet.doPost(request, response);
        }
        verify(response, times(2)).sendError(500, "No se pudo completar la operación.");
        verify(response).sendError(403);
        verify(response).sendError(eq(404), anyString());
        verifyNoInteractions(dispatcher);
    }

    private void authenticate(AuthenticatedUser user) {
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(WebSession.class.getName() + ".user")).thenReturn(user);
        when(session.getAttribute(WebSession.class.getName() + ".csrf")).thenReturn("csrf-token");
    }

    private void validPost() {
        authenticate(ODONTOLOGO);
        param("csrf", "csrf-token");
        param("accion", "registrar");
        param("cita", SNAPSHOT);
        param("observaciones", "Control clínico");
        param("tratamiento", "4");
        param("cantidad", "2");
    }

    private void param(String name, String... values) {
        when(request.getParameterValues(name)).thenReturn(values);
    }

    private static Registro registro() {
        return new Registro(12, PROGRAMACION, "Control clínico", List.of(new Linea(4, 2)));
    }
}

