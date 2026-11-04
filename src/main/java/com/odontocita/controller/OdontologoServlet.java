package com.odontocita.controller;

import com.odontocita.dao.OdontologoDao;
import com.odontocita.model.OdontologoData.Datos;
import com.odontocita.model.OdontologoData.Ficha;
import com.odontocita.model.OdontologoData.Registro;
import com.odontocita.model.OdontologoException;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import com.odontocita.security.WebSession;
import com.odontocita.service.OdontologoService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@WebServlet("/odontologos")
public class OdontologoServlet extends HttpServlet {

    private static final String NOT_FOUND = "No se encontró el odontólogo.";
    private static final String INVALID = "Los parámetros de la solicitud no son válidos.";
    private static final String UNAVAILABLE = "No se pudo completar la operación.";
    private static final List<String> DAYS = List.of("", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo");
    private final OdontologoDao dao;
    private final OdontologoService service;

    public OdontologoServlet() {
        dao = new OdontologoDao();
        service = new OdontologoService(dao);
    }

    OdontologoServlet(OdontologoService service) {
        dao = null;
        this.service = service;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        var user = prepare(request, response);
        if (user == null) return;
        boolean admin = user.role() == Role.ADMIN;
        try {
            switch (param(request, "vista")) {
                case "" -> {
                    if (user.role() == Role.ODONTOLOGO) {
                        detail(request, response, service.consultarPropia(user).orElse(null));
                    } else {
                        list(request, response, user);
                    }
                }
                case "detalle" -> detail(request, response, service.consultar(user, id(request, "id")).orElse(null));
                case "nuevo", "editar" -> {
                    if (!admin) {
                        response.sendError(403);
                        return;
                    }
                    int id = "editar".equals(param(request, "vista")) ? id(request, "id") : 0;
                    form(request, response, user, id, null, null);
                }
                default -> response.sendError(404, NOT_FOUND);
            }
        } catch (IllegalArgumentException invalid) {
            response.sendError(400, INVALID);
        } catch (OdontologoException failure) {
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
                    id = create ? 0 : id(request, "id");
                    Integer cuenta = create ? optionalId(request, "usuario") : null;
                    Integer especialidad = optionalId(request, "especialidad");
                    var datos = new Datos(param(request, "nombres"), param(request, "apellidos"),
                            param(request, "cop"), especialidad == null ? 0 : especialidad);
                    try {
                        if (create) {
                            id = service.registrar(user, new Registro(datos, cuenta == null ? 0 : cuenta));
                        } else {
                            service.editar(user, id, datos);
                        }
                    } catch (OdontologoException failure) {
                        if (status(failure) != 422) throw failure;
                        response.setStatus(422);
                        request.setAttribute("error", failure.getMessage());
                        form(request, response, user, id, datos, cuenta);
                        return;
                    }
                    message = create ? "Odontólogo registrado." : "Datos profesionales actualizados.";
                }
                case "estado" -> {
                    id = id(request, "id");
                    boolean activo = bool(param(request, "activo"));
                    try {
                        service.cambiarEstado(user, id, activo);
                    } catch (OdontologoException failure) {
                        if (status(failure) != 409 && status(failure) != 422) throw failure;
                        response.setStatus(409);
                        request.setAttribute("error", failure.getMessage());
                        detail(request, response, service.consultar(user, id).orElse(null));
                        return;
                    }
                    message = activo ? "Odontólogo activado." : "Odontólogo desactivado.";
                }
                default -> {
                    response.sendError(400, INVALID);
                    return;
                }
            }
            var session = request.getSession(false);
            if (session != null) session.setAttribute("odontologos.success." + id, message);
            response.sendRedirect(request.getContextPath() + "/odontologos?vista=detalle&id=" + id, 303);
        } catch (IllegalArgumentException invalid) {
            response.sendError(400, INVALID);
        } catch (OdontologoException failure) {
            sendFailure(response, failure);
        } catch (RuntimeException unexpected) {
            response.sendError(500, UNAVAILABLE);
        }
    }

    private static AuthenticatedUser prepare(HttpServletRequest request, HttpServletResponse response) throws IOException {
        var user = WebSession.current(request);
        var session = request.getSession(false);
        if (user == null || session == null) {
            response.sendError(401);
            return null;
        }
        request.setAttribute("canWrite", user.role() == Role.ADMIN);
        request.setAttribute("canList", user.role() != Role.ODONTOLOGO);
        request.setAttribute("csrfToken", WebSession.csrfToken(session));
        return user;
    }

    private void list(HttpServletRequest request, HttpServletResponse response, AuthenticatedUser user)
            throws ServletException, IOException {
        String texto = param(request, "q");
        Integer especialidad = optionalId(request, "especialidad");
        String estado = param(request, "activo");
        Integer page = optionalId(request, "pagina");
        int pagina = page == null ? 1 : page;
        if (pagina > Integer.MAX_VALUE / 20) throw new IllegalArgumentException();
        request.setAttribute("page", service.listar(user, texto, especialidad, estado.isEmpty() ? null : bool(estado), pagina));
        request.setAttribute("pageNumber", pagina);
        request.setAttribute("q", texto);
        request.setAttribute("selectedEspecialidad", especialidad);
        request.setAttribute("selectedEstado", estado);
        request.setAttribute("especialidades", service.especialidadesActivas(user));
        forward(request, response, "lista");
    }

    private void form(HttpServletRequest request, HttpServletResponse response, AuthenticatedUser user,
            int id, Datos entered, Integer cuenta) throws ServletException, IOException {
        if (id != 0) {
            var ficha = service.consultar(user, id).orElse(null);
            if (ficha == null) {
                response.sendError(404, NOT_FOUND);
                return;
            }
            var p = ficha.profesional();
            request.setAttribute("actual", p);
            if (entered == null) entered = new Datos(p.nombres(), p.apellidos(), p.cop(), p.especialidadId());
        }
        request.setAttribute("datos", entered);
        request.setAttribute("selectedCuenta", cuenta);
        request.setAttribute("especialidades", service.especialidadesActivas(user));
        if (id == 0) request.setAttribute("cuentas", service.cuentasElegibles(user));
        forward(request, response, "formulario");
    }

    private static void detail(HttpServletRequest request, HttpServletResponse response, Ficha ficha)
            throws ServletException, IOException {
        if (ficha == null) {
            response.sendError(404, NOT_FOUND);
            return;
        }
        request.setAttribute("ficha", ficha);
        request.setAttribute("dias", DAYS);
        var session = request.getSession(false);
        if (session != null) {
            synchronized (session) {
                String key = "odontologos.success." + ficha.profesional().id();
                request.setAttribute("success", session.getAttribute(key));
                session.removeAttribute(key);
            }
        }
        forward(request, response, "detalle");
    }

    private static int status(OdontologoException failure) {
        return switch (failure.motivo()) {
            case NO_AUTORIZADO -> 403;
            case NO_ENCONTRADO -> 404;
            case CITAS_PROTEGIDAS, CONFLICTO -> 409;
            case PERSISTENCIA -> 500;
            default -> 422;
        };
    }

    private static void sendFailure(HttpServletResponse response, OdontologoException failure) throws IOException {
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

    private static void forward(HttpServletRequest request, HttpServletResponse response, String name)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/odontologos/" + name + ".jsp").forward(request, response);
    }

    @Override
    public void destroy() {
        if (dao != null) dao.close();
    }
}

