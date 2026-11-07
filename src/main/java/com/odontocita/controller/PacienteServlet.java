package com.odontocita.controller;

import com.odontocita.dao.PacienteDao;
import com.odontocita.model.Paciente;
import com.odontocita.security.Role;
import com.odontocita.security.WebSession;
import com.odontocita.service.PacienteForm;
import com.odontocita.service.PacienteService;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.NoSuchElementException;

@WebServlet("/pacientes")
public class PacienteServlet extends HttpServlet {

    private static final String FLASH = PacienteServlet.class.getName() + ".success";
    private final PacienteDao dao;
    private final PacienteService service;

    public PacienteServlet() {
        dao = new PacienteDao();
        service = new PacienteService(dao);
    }

    PacienteServlet(PacienteService service) {
        dao = null;
        this.service = service;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!prepare(request, response)) {
            return;
        }
        try {
            String view = request.getParameter("vista");
            switch (view == null ? "" : view) {
                case "" -> {
                    String page = request.getParameter("pagina");
                    var results = service.search(request.getParameter("q"), page == null ? 1 : positiveInt(page));
                    request.setAttribute("patients", results.patients());
                    request.setAttribute("pageNumber", results.number());
                    request.setAttribute("hasNext", results.hasNext());
                    request.setAttribute("query", results.query());
                    render(request, response, "lista");
                }
                case "detalle" -> {
                    request.setAttribute("patient", service.find(positiveInt(request.getParameter("id"))));
                    var session = request.getSession(false);
                    if (session != null) {
                        synchronized (session) {
                            request.setAttribute("success", session.getAttribute(FLASH));
                            session.removeAttribute(FLASH);
                        }
                    }
                    render(request, response, "detalle");
                }
                case "nuevo", "editar" -> {
                    if (!Boolean.TRUE.equals(request.getAttribute("canWrite"))) {
                        response.sendError(HttpServletResponse.SC_FORBIDDEN);
                        return;
                    }
                    Integer id = "editar".equals(view) ? positiveInt(request.getParameter("id")) : null;
                    var form = id == null ? new PacienteForm(null, null, null, null, null)
                            : fromPatient(service.find(id));
                    renderForm(request, response, id, form);
                }
                default -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (IllegalArgumentException invalid) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Los parámetros de consulta no son válidos.");
        } catch (NoSuchElementException missing) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Paciente no encontrado.");
        } catch (PersistenceException | IllegalStateException unavailable) {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "No se pudieron consultar los pacientes.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding(StandardCharsets.UTF_8);
        if (!prepare(request, response)) {
            return;
        }
        if (!Boolean.TRUE.equals(request.getAttribute("canWrite")) || !WebSession.validCsrf(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        Integer id;
        try {
            String submittedId = request.getParameter("id");
            id = submittedId == null ? null : positiveInt(submittedId);
        } catch (IllegalArgumentException invalid) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Identificador de paciente inválido.");
            return;
        }
        var form = new PacienteForm(request.getParameter("dni"), request.getParameter("nombres"),
                request.getParameter("apellidos"), request.getParameter("telefono"),
                request.getParameter("fechaNacimiento"));
        int savedId;
        try {
            savedId = service.save(id, form);
        } catch (PacienteService.InvalidFormException invalid) {
            response.setStatus(422);
            request.setAttribute("errors", invalid.errors());
            renderForm(request, response, id, form);
            return;
        } catch (NoSuchElementException missing) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Paciente no encontrado.");
            return;
        } catch (PersistenceException | IllegalStateException unavailable) {
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            request.setAttribute("saveError", "No se pudo guardar el paciente. Inténtalo más tarde.");
            renderForm(request, response, id, form);
            return;
        }
        var session = request.getSession(false);
        if (session != null) {
            session.setAttribute(FLASH, id == null
                    ? "Paciente registrado correctamente." : "Paciente actualizado correctamente.");
        }
        response.sendRedirect(request.getContextPath() + "/pacientes?vista=detalle&id=" + savedId,
                HttpServletResponse.SC_SEE_OTHER);
    }

    private boolean prepare(HttpServletRequest request, HttpServletResponse response) throws IOException {
        var user = WebSession.current(request);
        var session = request.getSession(false);
        if (user == null || session == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }
        request.setAttribute("canWrite", user.role() == Role.ADMIN || user.role() == Role.RECEPCION);
        request.setAttribute("canInvite", user.role() == Role.ADMIN);
        request.setAttribute("csrfToken", WebSession.csrfToken(session));
        return true;
    }

    private int positiveInt(String value) {
        int result = Integer.parseInt(value);
        if (result < 1) {
            throw new IllegalArgumentException();
        }
        return result;
    }

    private PacienteForm fromPatient(Paciente patient) {
        return new PacienteForm(patient.getDni(), patient.getNombres(), patient.getApellidos(), patient.getTelefono(),
                patient.getFechaNacimiento() == null ? null : patient.getFechaNacimiento().toString());
    }

    private void renderForm(HttpServletRequest request, HttpServletResponse response, Integer id, PacienteForm form)
            throws ServletException, IOException {
        request.setAttribute("patientId", id);
        request.setAttribute("form", form);
        render(request, response, "formulario");
    }

    private void render(HttpServletRequest request, HttpServletResponse response, String view)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/pacientes/" + view + ".jsp").forward(request, response);
    }

    @Override
    public void destroy() {
        if (dao != null) {
            dao.close();
        }
    }
}
