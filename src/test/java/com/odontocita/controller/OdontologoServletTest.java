package com.odontocita.controller;

import com.odontocita.dao.OdontologoDao;
import com.odontocita.model.OdontologoData.*;
import com.odontocita.model.OdontologoException;
import static com.odontocita.model.OdontologoException.Motivo.*;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import com.odontocita.security.WebSession;
import com.odontocita.service.OdontologoService;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OdontologoServletTest {
    private final OdontologoDao dao = mock(OdontologoDao.class);
    private final OdontologoServlet servlet = new OdontologoServlet(new OdontologoService(dao));
    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final HttpServletResponse response = mock(HttpServletResponse.class);
    private final HttpSession session = mock(HttpSession.class);
    private final RequestDispatcher dispatcher = mock(RequestDispatcher.class);
    private static final Datos DATOS = new Datos("Ana", "Torres", "COP-A", 2);
    private static final Ficha FICHA = new Ficha(new Resumen(7, "Ana", "Torres", "COP-A", 2, "General", true), List.of());

    OdontologoServletTest() {
        when(request.getRequestDispatcher(anyString())).thenReturn(dispatcher);
        when(request.getContextPath()).thenReturn("/OdontoCita");
    }

    @Test
    void receptionListsWithFiltersAndReadsOperationalDetails() throws Exception {
        login(Role.RECEPCION);
        param("q", "Torres");
        param("especialidad", "2");
        param("activo", "true");
        param("pagina", "2");
        servlet.doGet(request, response);
        verify(dao).listar("Torres", 2, true, 20, 21);
        verify(request).setAttribute("pageNumber", 2);
        param("vista", "detalle");
        param("id", "7");
        when(dao.consultar(7, null)).thenReturn(Optional.of(FICHA));
        servlet.doGet(request, response);
        verify(request).setAttribute("ficha", FICHA);
        verify(request, never()).setAttribute(eq("cuentas"), any());
    }

    @Test
    void dentistOpensOwnProfileAndForeignIdReturns404() throws Exception {
        login(Role.ODONTOLOGO);
        when(dao.consultarPropia(3)).thenReturn(Optional.of(FICHA));
        servlet.doGet(request, response);
        verify(request).setAttribute("ficha", FICHA);
        param("vista", "detalle");
        param("id", "8");
        servlet.doGet(request, response);
        verify(dao).consultar(8, 3);
        verify(response).sendError(eq(404), anyString());
    }

    @Test
    void rejectsUnauthorizedOperationsAndMissingCsrf() throws Exception {
        for (var role : List.of(Role.RECEPCION, Role.ODONTOLOGO)) {
            login(role);
            param("vista", "nuevo");
            servlet.doGet(request, response);
            servlet.doPost(request, response);
        }
        login(Role.ADMIN);
        servlet.doPost(request, response);
        verify(response, times(5)).sendError(403);
        verifyNoInteractions(dao);
    }

    @Test
    void createsEditsAndActivatesWithPrg() throws Exception {
        post("registrar");
        when(dao.registrar(new Registro(DATOS, 11))).thenReturn(7);
        servlet.doPost(request, response);
        post("editar");
        param("usuario", "999");
        servlet.doPost(request, response);
        verify(dao).editar(7, DATOS);
        post("estado");
        param("activo", "true");
        servlet.doPost(request, response);
        verify(dao).cambiarEstado(7, true);
        verify(response, times(3)).sendRedirect("/OdontoCita/odontologos?vista=detalle&id=7", 303);
    }

    @Test
    void preservesCorrectableInputAndRejectsProtectedDeactivation() throws Exception {
        post("registrar");
        when(dao.registrar(new Registro(DATOS, 11))).thenThrow(new OdontologoException(COP_DUPLICADO))
                .thenThrow(new OdontologoException(CUENTA_NO_ELEGIBLE));
        servlet.doPost(request, response);
        servlet.doPost(request, response);
        verify(response, times(2)).setStatus(422);
        verify(request, times(2)).setAttribute("datos", DATOS);
        verify(request, times(2)).setAttribute("selectedCuenta", 11);
        post("estado");
        param("activo", "false");
        doThrow(new OdontologoException(CITAS_PROTEGIDAS)).when(dao).cambiarEstado(7, false);
        when(dao.consultar(7, null)).thenReturn(Optional.of(FICHA));
        servlet.doPost(request, response);
        verify(response).setStatus(409);
        verify(request).setAttribute("ficha", FICHA);
        verify(response, never()).sendRedirect(anyString(), anyInt());
    }

    @Test
    void malformedRequestsAndPersistenceFailuresHaveSafeResponses() throws Exception {
        post("editar");
        param("id", "x");
        servlet.doPost(request, response);
        verify(response).sendError(eq(400), anyString());
        param("id", "7");
        doThrow(new OdontologoException(PERSISTENCIA, new IllegalStateException("SQL interno")))
                .when(dao).editar(7, DATOS);
        servlet.doPost(request, response);
        verify(response).sendError(500, "No se pudo completar la operación.");
    }

    private void login(Role role) {
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(WebSession.class.getName() + ".user")).thenReturn(new AuthenticatedUser(3, "fixture", role));
        when(session.getAttribute(WebSession.class.getName() + ".csrf")).thenReturn("token");
    }

    private void post(String action) {
        login(Role.ADMIN);
        param("csrf", "token");
        param("accion", action);
        param("id", "7");
        param("nombres", "Ana");
        param("apellidos", "Torres");
        param("cop", "COP-A");
        param("especialidad", "2");
        param("usuario", "11");
    }

    private void param(String name, String value) {
        when(request.getParameterValues(name)).thenReturn(new String[]{value});
    }
}

