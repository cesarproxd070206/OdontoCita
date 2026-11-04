package com.odontocita.controller;

import com.odontocita.dao.HorarioOdontologoDao;
import com.odontocita.model.HorarioOdontologoData.Bloque;
import com.odontocita.model.HorarioOdontologoData.Franja;
import com.odontocita.model.HorarioOdontologoException;
import static com.odontocita.model.HorarioOdontologoException.Motivo.NO_ENCONTRADO;
import com.odontocita.model.OdontologoData.Opcion;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import com.odontocita.security.WebSession;
import com.odontocita.service.HorarioOdontologoService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

@WebServlet("/horarios")
public class HorarioOdontologoServlet extends HttpServlet {

    private static final String INVALID = "Los parámetros de la solicitud no son válidos.";
    private static final String UNAVAILABLE = "No se pudo completar la operación.";
    private static final List<String> DAYS = List.of("", "Lunes", "Martes", "Miércoles",
            "Jueves", "Viernes", "Sábado", "Domingo");
    private final HorarioOdontologoDao dao;
    private final HorarioOdontologoService service;

    public HorarioOdontologoServlet() {
        dao = new HorarioOdontologoDao();
        service = new HorarioOdontologoService(dao);
    }

    HorarioOdontologoServlet(HorarioOdontologoService service) {
        dao = null;
        this.service = service;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        var user = prepare(request, response);
        if (user == null) return;
        try {
            String view = param(request, "vista");
            switch (view) {
                case "" -> list(request, response, user);
                case "detalle" -> detail(request, response, user, required(user, id(request, "id")));
                case "nuevo", "editar" -> {
                    if (user.role() != Role.ADMIN) {
                        response.sendError(403);
                        return;
                    }
                    var bloque = "editar".equals(view) ? required(user, id(request, "id")) : null;
                    Integer selected = bloque == null ? optionalId(request, "odontologo") : Integer.valueOf(bloque.odontologoId());
                    form(request, response, user, bloque, selected, bloque == null ? null : bloque.franja());
                }
                default -> response.sendError(404);
            }
        } catch (IllegalArgumentException invalid) {
            response.sendError(400, INVALID);
        } catch (HorarioOdontologoException failure) {
            sendFailure(response, failure);
        } catch (RuntimeException unexpected) {
            response.sendError(500, UNAVAILABLE);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding(StandardCharsets.UTF_8);
        var user = prepare(request, response);
        if (user == null) return;
        if (user.role() != Role.ADMIN || !WebSession.validCsrf(request)) {
            response.sendError(403);
            return;
        }
        try {
            String action = param(request, "accion");
            int id;
            String message;
            switch (action) {
                case "registrar", "editar" -> {
                    boolean create = "registrar".equals(action);
                    Bloque bloque = create ? null : required(user, id(request, "id"));
                    int profesional = create ? id(request, "odontologo") : bloque.odontologoId();
                    String dia = param(request, "dia");
                    var franja = new Franja(dia.isEmpty() ? 0 : Integer.parseInt(dia),
                            time(param(request, "inicio")), time(param(request, "fin")));
                    try {
                        if (create) {
                            id = service.registrar(user, profesional, franja);
                        } else {
                            id = bloque.id();
                            service.editar(user, profesional, id, franja);
                        }
                    } catch (HorarioOdontologoException failure) {
                        formError(request, response, failure);
                        form(request, response, user, bloque, profesional, franja);
                        return;
                    }
                    message = create ? "Bloque horario registrado." : "Bloque horario actualizado.";
                }
                case "estado" -> {
                    id = id(request, "id");
                    var bloque = required(user, id);
                    boolean activo = bool(param(request, "activo"));
                    try {
                        service.cambiarEstado(user, bloque.odontologoId(), id, activo);
                    } catch (HorarioOdontologoException failure) {
                        formError(request, response, failure);
                        detail(request, response, user, required(user, id));
                        return;
                    }
                    message = activo ? "Bloque horario activado." : "Bloque horario desactivado.";
                }
                default -> {
                    response.sendError(400, INVALID);
                    return;
                }
            }
            var session = request.getSession(false);
            if (session != null) session.setAttribute("horarios.success." + id, message);
            response.sendRedirect(request.getContextPath() + "/horarios?vista=detalle&id=" + id, 303);
        } catch (IllegalArgumentException | DateTimeParseException invalid) {
            response.sendError(400, INVALID);
        } catch (HorarioOdontologoException failure) {
            sendFailure(response, failure);
        } catch (RuntimeException unexpected) {
            response.sendError(500, UNAVAILABLE);
        }
    }

    private void list(HttpServletRequest request, HttpServletResponse response, AuthenticatedUser user)
            throws ServletException, IOException {
        var profesionales = service.profesionales(user);
        Integer id = optionalId(request, "odontologo");
        var selected = id == null ? profesionales.stream().findFirst().orElse(null) : profesional(profesionales, id);
        request.setAttribute("profesionales", profesionales);
        request.setAttribute("profesional", selected);
        request.setAttribute("showSelector", user.role() != Role.ODONTOLOGO);
        if (selected != null) {
            var semana = service.semanal(user, selected.id(), null);
            request.setAttribute("semana", semana);
            request.setAttribute("sinBloques", semana.stream().allMatch(dia -> dia.bloques().isEmpty()));
        }
        forward(request, response, "lista");
    }

    private void detail(HttpServletRequest request, HttpServletResponse response, AuthenticatedUser user, Bloque bloque)
            throws ServletException, IOException {
        request.setAttribute("bloque", bloque);
        request.setAttribute("profesional", profesional(service.profesionales(user), bloque.odontologoId()));
        var session = request.getSession(false);
        if (session != null) {
            synchronized (session) {
                String key = "horarios.success." + bloque.id();
                request.setAttribute("success", session.getAttribute(key));
                session.removeAttribute(key);
            }
        }
        forward(request, response, "detalle");
    }

    private void form(HttpServletRequest request, HttpServletResponse response, AuthenticatedUser user,
            Bloque bloque, Integer selected, Franja franja) throws ServletException, IOException {
        request.setAttribute("bloque", bloque);
        request.setAttribute("selected", selected);
        request.setAttribute("franja", franja);
        if (bloque == null) {
            request.setAttribute("profesionales", service.profesionalesElegibles(user));
        } else {
            request.setAttribute("profesional", profesional(service.profesionales(user), bloque.odontologoId()));
        }
        forward(request, response, "formulario");
    }

    private Bloque required(AuthenticatedUser user, int id) {
        return service.consultar(user, id).orElseThrow(() -> new HorarioOdontologoException(NO_ENCONTRADO));
    }

    private static Opcion profesional(List<Opcion> profesionales, int id) {
        return profesionales.stream().filter(p -> p.id() == id).findFirst()
                .orElseThrow(() -> new HorarioOdontologoException(NO_ENCONTRADO));
    }

    private static AuthenticatedUser prepare(HttpServletRequest request, HttpServletResponse response) throws IOException {
        var user = WebSession.current(request);
        var session = request.getSession(false);
        if (user == null || session == null) {
            response.sendError(401);
            return null;
        }
        request.setAttribute("canWrite", user.role() == Role.ADMIN);
        request.setAttribute("dias", DAYS);
        request.setAttribute("csrfToken", WebSession.csrfToken(session));
        return user;
    }

    private static void formError(HttpServletRequest request, HttpServletResponse response,
            HorarioOdontologoException failure) {
        int status = status(failure);
        if (status != 409 && status != 422) throw failure;
        response.setStatus(status);
        request.setAttribute("error", failure.getMessage());
        request.setAttribute("bloqueExistente", failure.bloqueExistente());
        request.setAttribute("citasAfectadas", failure.citasAfectadas());
    }

    private static int status(HorarioOdontologoException failure) {
        return switch (failure.motivo()) {
            case NO_AUTORIZADO -> 403;
            case NO_ENCONTRADO -> 404;
            case DUPLICADO, REACTIVAR_EXISTENTE, SOLAPAMIENTO, CITAS_PROTEGIDAS, CONFLICTO -> 409;
            case PERSISTENCIA -> 500;
            default -> 422;
        };
    }

    private static void sendFailure(HttpServletResponse response, HorarioOdontologoException failure) throws IOException {
        int status = status(failure);
        response.sendError(status, status == 500 ? UNAVAILABLE : failure.getMessage());
    }

    private static String param(HttpServletRequest request, String name) {
        String[] values = request.getParameterValues(name);
        if (values == null) return "";
        if (values.length != 1) throw new IllegalArgumentException();
        return values[0];
    }

    private static int id(HttpServletRequest request, String name) {
        Integer value = optionalId(request, name);
        if (value == null) throw new IllegalArgumentException();
        return value;
    }

    private static Integer optionalId(HttpServletRequest request, String name) {
        String value = param(request, name);
        if (value.isEmpty()) return null;
        int result = Integer.parseInt(value);
        if (result < 1) throw new IllegalArgumentException();
        return result;
    }

    private static boolean bool(String value) {
        return switch (value) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException();
        };
    }

    private static LocalTime time(String value) {
        return value.isEmpty() ? null : LocalTime.parse(value);
    }

    private static void forward(HttpServletRequest request, HttpServletResponse response, String name)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/horarios/" + name + ".jsp").forward(request, response);
    }

    @Override
    public void destroy() {
        if (dao != null) dao.close();
    }
}

