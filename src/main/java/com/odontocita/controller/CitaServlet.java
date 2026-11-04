package com.odontocita.controller;

import com.odontocita.dao.CitaDao;
import com.odontocita.model.Cita;
import com.odontocita.security.WebSession;
import com.odontocita.service.CitaService;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.NoSuchElementException;

@WebServlet("/citas")
public class CitaServlet extends HttpServlet {

    private final CitaDao dao;
    private final CitaService service;

    public CitaServlet() {
        dao = new CitaDao();
        service = new CitaService(dao, Clock.system(ZoneId.of("America/Lima")));
    }

    CitaServlet(CitaService service) {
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
        boolean writer = CitaService.canWrite(user);
        request.setAttribute("canWrite", writer);
        request.setAttribute("csrfToken", WebSession.csrfToken(session));
        request.setAttribute("states", Cita.Estado.values());

        try {
            switch (value(request, "vista")) {
                case "" -> {
                    var date = date(request);
                    var patient = number(request, "paciente");
                    var dentist = number(request, "odontologo");
                    String status = value(request, "estado");
                    int page = value(request, "pagina").isEmpty() ? 1 : positive(value(request, "pagina"));
                    request.setAttribute("page", service.search(user, date, patient, dentist,
                            status.isEmpty() ? null : Cita.Estado.valueOf(status), page));
                    request.setAttribute("pageNumber", page);
                    request.setAttribute("choices", service.choices(user, false));
                    selections(request, date, patient, dentist);
                    request.setAttribute("selectedStatus", status);
                    view(request, response, "lista");
                }
                case "detalle" -> {
                    int id = positive(value(request, "id"));
                    request.setAttribute("appointment", service.find(user, id));
                    synchronized (session) {
                        request.setAttribute("success", session.getAttribute("citas.success." + id));
                        session.removeAttribute("citas.success." + id);
                    }
                    view(request, response, "detalle");
                }
                case "nuevo", "reprogramar", "disponibilidad" -> {
                    if (!writer) {
                        response.sendError(403);
                        return;
                    }
                    String mode = value(request, "vista");
                    if ("disponibilidad".equals(mode)) {
                        var date = date(request);
                        var patient = number(request, "paciente");
                        var dentist = number(request, "odontologo");
                        selections(request, date, patient, dentist);
                        request.setAttribute("choices", service.choices(user, true));
                        if (date != null && dentist != null) {
                            try {
                                request.setAttribute("intervals", service.availability(user, dentist, patient, date));
                            } catch (IllegalArgumentException invalid) {
                                request.setAttribute("error", invalid.getMessage());
                            }
                        }
                        view(request, response, "disponibilidad");
                    } else {
                        var appointment = "reprogramar".equals(mode) ? service.find(user, positive(value(request, "id"))) : null;
                        if (appointment != null && appointment.getEstado() != Cita.Estado.PROGRAMADA) {
                            response.sendError(409, "Solo se puede reprogramar una cita programada.");
                            return;
                        }
                        if (appointment == null) {
                            selections(request, date(request), number(request, "paciente"), number(request, "odontologo"));
                        } else {
                            selections(request, appointment.getFecha(), null, null);
                            request.setAttribute("start", appointment.getHoraInicio());
                            request.setAttribute("end", appointment.getHoraFin());
                        }
                        form(request, response, user, appointment);
                    }
                }
                default -> response.sendError(404);
            }
        } catch (NoSuchElementException missing) {
            response.sendError(404, "No se encontró la cita o el registro solicitado.");
        } catch (IllegalArgumentException | DateTimeParseException invalid) {
            response.sendError(400, "Los parámetros de consulta no son válidos.");
        } catch (PersistenceException | IllegalStateException unavailable) {
            response.sendError(503, "No se pudo consultar la agenda.");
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
        if (!CitaService.canWrite(user) || !WebSession.validCsrf(request)) {
            response.sendError(403);
            return;
        }

        try {
            String action = value(request, "accion");
            int id;
            String message;
            switch (action) {
                case "cancelar" -> {
                    id = positive(value(request, "id"));
                    service.cancel(user, id);
                    message = "Cita cancelada.";
                }
                case "registrar", "reprogramar" -> {
                    Integer editId = "reprogramar".equals(action) ? positive(value(request, "id")) : null;
                    var appointment = editId == null ? null : service.find(user, editId);
                    try {
                        id = service.save(user, editId, number(request, "paciente"), number(request, "odontologo"),
                                date(request), LocalTime.parse(value(request, "inicio")), LocalTime.parse(value(request, "fin")),
                                value(request, "motivo"));
                    } catch (IllegalArgumentException | DateTimeParseException invalid) {
                        var session = request.getSession(false);
                        if (session == null) {
                            response.sendError(401);
                            return;
                        }
                        response.setStatus(422);
                        request.setAttribute("csrfToken", WebSession.csrfToken(session));
                        request.setAttribute("error", invalid instanceof DateTimeParseException
                                ? "Indica una fecha y horas válidas." : invalid.getMessage());
                        request.setAttribute("selectedDate", value(request, "fecha"));
                        request.setAttribute("selectedPatient", value(request, "paciente"));
                        request.setAttribute("selectedDentist", value(request, "odontologo"));
                        request.setAttribute("start", value(request, "inicio"));
                        request.setAttribute("end", value(request, "fin"));
                        request.setAttribute("reason", value(request, "motivo"));
                        form(request, response, user, appointment);
                        return;
                    }
                    message = editId == null ? "Cita registrada." : "Cita reprogramada.";
                }
                default -> {
                    response.sendError(400, "Acción de cita inválida.");
                    return;
                }
            }
            var session = request.getSession(false);
            if (session != null) {
                session.setAttribute("citas.success." + id, message);
            }
            response.sendRedirect(request.getContextPath() + "/citas?vista=detalle&id=" + id, 303);
        } catch (NoSuchElementException missing) {
            response.sendError(404, "No se encontró la cita, el paciente o el odontólogo.");
        } catch (NumberFormatException invalid) {
            response.sendError(400, "Identificador inválido.");
        } catch (IllegalArgumentException invalid) {
            response.sendError(409, invalid.getMessage());
        } catch (PersistenceException | IllegalStateException unavailable) {
            response.sendError(503, "No se pudo guardar el cambio. Inténtalo de nuevo.");
        }
    }

    private void form(HttpServletRequest request, HttpServletResponse response,
            com.odontocita.security.AuthenticatedUser user, Cita appointment) throws ServletException, IOException {
        request.setAttribute("appointment", appointment);
        if (appointment == null) {
            request.setAttribute("choices", service.choices(user, true));
        }
        view(request, response, "formulario");
    }

    private void selections(HttpServletRequest request, LocalDate date, Integer patient, Integer dentist) {
        request.setAttribute("selectedDate", date);
        request.setAttribute("selectedPatient", patient);
        request.setAttribute("selectedDentist", dentist);
    }

    private void view(HttpServletRequest request, HttpServletResponse response, String name)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/citas/" + name + ".jsp").forward(request, response);
    }

    private LocalDate date(HttpServletRequest request) {
        String input = value(request, "fecha");
        return input.isEmpty() ? null : LocalDate.parse(input);
    }

    private Integer number(HttpServletRequest request, String name) {
        String input = value(request, name);
        return input.isEmpty() ? null : positive(input);
    }

    private int positive(String value) {
        int number = Integer.parseInt(value);
        if (number < 1) {
            throw new NumberFormatException("Identificador inválido.");
        }
        return number;
    }

    private String value(HttpServletRequest request, String name) {
        String input = request.getParameter(name);
        return input == null ? "" : input.strip();
    }

    @Override
    public void destroy() {
        if (dao != null) {
            dao.close();
        }
    }
}
