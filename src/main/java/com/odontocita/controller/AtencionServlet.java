package com.odontocita.controller;

import com.odontocita.dao.AtencionDao;
import com.odontocita.model.AtencionData.Linea;
import com.odontocita.model.AtencionData.Programacion;
import com.odontocita.model.AtencionData.Registro;
import com.odontocita.model.AtencionException;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import com.odontocita.security.WebSession;
import com.odontocita.service.AtencionService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/atenciones")
public class AtencionServlet extends HttpServlet {

    private static final int PAGE_SIZE = 20;
    private static final String BAD_REQUEST = "Los parámetros de la solicitud no son válidos.";
    private static final String NOT_FOUND = "No se encontró el recurso solicitado.";
    private static final String UNAVAILABLE = "No se pudo completar la operación.";

    private final AtencionDao dao;
    private final AtencionService service;

    public AtencionServlet() {
        dao = new AtencionDao();
        service = new AtencionService(dao);
    }

    AtencionServlet(AtencionService service) {
        dao = null;
        this.service = service;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        var user = WebSession.current(request);
        if (user == null) {
            response.sendError(401);
            return;
        }
        var session = request.getSession(false);
        if (session == null) {
            response.sendError(401);
            return;
        }
        request.setAttribute("csrfToken", WebSession.csrfToken(session));
        request.setAttribute("canRegister", user.role() == Role.ODONTOLOGO);
        try {
            switch (parameter(request, "vista")) {
                case "" -> {
                    int page = page(request);
                    paginate(request, "atenciones", service.listar(user, offset(page), PAGE_SIZE + 1), page);
                    forward(request, response, "lista");
                }
                case "detalle" -> {
                    int id = positive(parameter(request, "id"));
                    var ficha = service.consultar(user, id);
                    if (ficha.isEmpty()) {
                        response.sendError(404, NOT_FOUND);
                        return;
                    }
                    request.setAttribute("ficha", ficha.get());
                    if (ficha.get() instanceof com.odontocita.model.AtencionData.Clinica clinica) {
                        request.setAttribute("resumen", clinica.resumen());
                        request.setAttribute("clinica", clinica);
                    } else {
                        request.setAttribute("resumen", ficha.get());
                    }
                    synchronized (session) {
                        String key = "atenciones.success." + id;
                        request.setAttribute("success", session.getAttribute(key));
                        session.removeAttribute(key);
                    }
                    forward(request, response, "detalle");
                }
                case "nuevo" -> {
                    if (user.role() != Role.ODONTOLOGO) {
                        response.sendError(403);
                        return;
                    }
                    form(request, response, user, page(request));
                }
                default -> response.sendError(404, NOT_FOUND);
            }
        } catch (IllegalArgumentException invalid) {
            response.sendError(400, BAD_REQUEST);
        } catch (AtencionException failure) {
            sendFailure(response, failure);
        } catch (RuntimeException unexpected) {
            response.sendError(500, UNAVAILABLE);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding(StandardCharsets.UTF_8);
        var user = WebSession.current(request);
        if (user == null) {
            response.sendError(401);
            return;
        }
        if (user.role() != Role.ODONTOLOGO || !WebSession.validCsrf(request)) {
            response.sendError(403);
            return;
        }

        try {
            if (!"registrar".equals(parameter(request, "accion"))) {
                response.sendError(400, BAD_REQUEST);
                return;
            }
            int page = page(request);
            String selection = parameter(request, "cita");
            Registro registro = registro(request, selection);
            try {
                int id = service.registrar(user, registro);
                var session = request.getSession(false);
                if (session != null) {
                    session.setAttribute("atenciones.success." + id, "Atención registrada. La cita quedó atendida.");
                }
                response.sendRedirect(request.getContextPath() + "/atenciones?vista=detalle&id=" + id, 303);
            } catch (AtencionException failure) {
                switch (failure.motivo()) {
                    case TRATAMIENTO_NO_DISPONIBLE, TRATAMIENTO_REPETIDO, TRATAMIENTOS_REQUERIDOS,
                            CANTIDAD_INVALIDA, OBSERVACIONES_LARGAS, IMPORTE_INVALIDO ->
                        redisplay(request, response, user, page, selection, registro, failure, false);
                    case CITA_NO_ELEGIBLE, ATENCION_DUPLICADA, PROGRAMACION_CAMBIADA, CONFLICTO ->
                        redisplay(request, response, user, page, selection, registro, failure, true);
                    default -> sendFailure(response, failure);
                }
            }
        } catch (IllegalArgumentException | DateTimeParseException invalid) {
            response.sendError(400, BAD_REQUEST);
        } catch (AtencionException failure) {
            sendFailure(response, failure);
        } catch (RuntimeException unexpected) {
            response.sendError(500, UNAVAILABLE);
        }
    }

    private static Registro registro(HttpServletRequest request, String selection) {
        String[] snapshot = selection.split("\\|", -1);
        if (snapshot.length != 4) {
            throw new IllegalArgumentException();
        }
        int id = positive(snapshot[0]);
        var programacion = new Programacion(LocalDate.parse(snapshot[1]),
                LocalTime.parse(snapshot[2]), LocalTime.parse(snapshot[3]));
        String[] treatments = request.getParameterValues("tratamiento");
        String[] quantities = request.getParameterValues("cantidad");
        if ((treatments == null) != (quantities == null)
                || treatments != null && treatments.length != quantities.length) {
            throw new IllegalArgumentException();
        }
        var lines = new ArrayList<Linea>();
        if (treatments != null) {
            for (int i = 0; i < treatments.length; i++) {
                int treatment = positive(treatments[i]);
                if (!quantities[i].isBlank()) {
                    lines.add(new Linea(treatment, Integer.parseInt(quantities[i].strip())));
                }
            }
        }
        return new Registro(id, programacion, parameter(request, "observaciones"), List.copyOf(lines));
    }

    private void redisplay(HttpServletRequest request, HttpServletResponse response, AuthenticatedUser user,
            int page, String selection, Registro registro, AtencionException failure, boolean refresh)
            throws IOException, ServletException {
        request.setAttribute("error", failure.getMessage());
        request.setAttribute("requiresRefresh", refresh);
        request.setAttribute("selectedCita", refresh ? "" : selection);
        request.setAttribute("registro", registro);
        var cantidades = new java.util.LinkedHashMap<Integer, Integer>();
        for (var line : registro.lineas()) {
            cantidades.putIfAbsent(line.tratamientoId(), line.cantidad());
        }
        request.setAttribute("cantidades", cantidades);
        response.setStatus(refresh ? 409 : 422);
        form(request, response, user, page);
    }

    private void form(HttpServletRequest request, HttpServletResponse response, AuthenticatedUser user, int page)
            throws IOException, ServletException {
        var session = request.getSession(false);
        if (session == null) {
            response.sendError(401);
            return;
        }
        request.setAttribute("csrfToken", WebSession.csrfToken(session));
        paginate(request, "citasElegibles", service.citasElegibles(user, offset(page), PAGE_SIZE + 1), page);
        request.setAttribute("tratamientosActivos", service.tratamientosActivos(user));
        forward(request, response, "formulario");
    }

    private static void sendFailure(HttpServletResponse response, AtencionException failure) throws IOException {
        switch (failure.motivo()) {
            case NO_AUTORIZADO -> response.sendError(403);
            case CITA_INEXISTENTE -> response.sendError(404, NOT_FOUND);
            case PERSISTENCIA -> response.sendError(500, UNAVAILABLE);
            case CITA_NO_ELEGIBLE, ATENCION_DUPLICADA, PROGRAMACION_CAMBIADA, CONFLICTO ->
                response.sendError(409, failure.getMessage());
            default -> response.sendError(422, failure.getMessage());
        }
    }

    private static void paginate(HttpServletRequest request, String attribute, List<?> rows, int page) {
        request.setAttribute(attribute, rows.subList(0, Math.min(rows.size(), PAGE_SIZE)));
        request.setAttribute("pageNumber", page);
        request.setAttribute("hasPrevious", page > 1);
        request.setAttribute("hasNext", rows.size() > PAGE_SIZE && page < Integer.MAX_VALUE / PAGE_SIZE);
    }

    private static int page(HttpServletRequest request) {
        String value = parameter(request, "pagina");
        int page = value.isEmpty() ? 1 : positive(value);
        if (page > Integer.MAX_VALUE / PAGE_SIZE) {
            throw new IllegalArgumentException();
        }
        return page;
    }

    private static int offset(int page) {
        return (page - 1) * PAGE_SIZE;
    }

    private static int positive(String value) {
        int result = Integer.parseInt(value);
        if (result < 1) {
            throw new IllegalArgumentException();
        }
        return result;
    }

    private static String parameter(HttpServletRequest request, String name) {
        String[] values = request.getParameterValues(name);
        if (values == null) {
            return "";
        }
        if (values.length != 1) {
            throw new IllegalArgumentException();
        }
        return values[0];
    }

    private static void forward(HttpServletRequest request, HttpServletResponse response, String view)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/atenciones/" + view + ".jsp").forward(request, response);
    }

    @Override
    public void destroy() {
        if (dao != null) {
            dao.close();
        }
    }
}

