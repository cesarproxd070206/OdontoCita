package com.odontocita.controller;

import com.odontocita.dao.InvitacionPacienteDao;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import com.odontocita.security.WebSession;
import com.odontocita.service.InvitacionPacienteService;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.NoSuchElementException;

@WebServlet("/invitaciones-paciente")
public class InvitacionPacienteServlet extends HttpServlet {

    private final InvitacionPacienteDao dao;
    private final InvitacionPacienteService service;

    public InvitacionPacienteServlet() {
        dao = new InvitacionPacienteDao();
        service = new InvitacionPacienteService(dao);
    }

    InvitacionPacienteServlet(InvitacionPacienteService service) {
        dao = null;
        this.service = service;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        var admin = autorizar(request, response);
        if (admin == null) return;
        try {
            mostrar(request, response, admin, idPaciente(request));
        } catch (IllegalArgumentException invalid) {
            response.sendError(400);
        } catch (NoSuchElementException missing) {
            response.sendError(404);
        } catch (PersistenceException | IllegalStateException unavailable) {
            response.sendError(503, "No se pudieron consultar las invitaciones.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        request.setCharacterEncoding(StandardCharsets.UTF_8);
        var admin = autorizar(request, response);
        if (admin == null) return;
        if (!WebSession.validCsrf(request)) {
            response.sendError(403);
            return;
        }
        try {
            int paciente = idPaciente(request);
            String accion = request.getParameter("accion");
            if ("emitir".equals(accion)) {
                if (!"si".equals(request.getParameter("identidadVerificada"))) {
                    response.setStatus(422);
                    request.setAttribute("error", "Confirma que verificaste presencialmente la identidad.");
                } else {
                    var codigo = service.emitir(admin, paciente);
                    if (codigo.isPresent()) {
                        request.setAttribute("codigoEmitido", codigo.get());
                        request.setAttribute("pacienteId", paciente);
                        forward(request, response);
                        return;
                    }
                    response.setStatus(409);
                    request.setAttribute("error", "La ficha no está disponible para emitir una invitación.");
                }
                mostrar(request, response, admin, paciente);
            } else if ("revocar".equals(accion)) {
                long invitacion = Long.parseLong(request.getParameter("invitacion"));
                if (invitacion < 1) throw new IllegalArgumentException();
                if (service.revocar(admin, paciente, invitacion)) {
                    response.sendRedirect(request.getContextPath() + "/invitaciones-paciente?paciente=" + paciente, 303);
                } else {
                    response.setStatus(409);
                    request.setAttribute("error", "La invitación ya no está vigente.");
                    mostrar(request, response, admin, paciente);
                }
            } else {
                response.sendError(400);
            }
        } catch (IllegalArgumentException invalid) {
            response.sendError(400);
        } catch (NoSuchElementException missing) {
            response.sendError(404);
        } catch (SecurityException denied) {
            response.sendError(403);
        } catch (PersistenceException | IllegalStateException unavailable) {
            response.sendError(503, "No se pudo completar la operación.");
        }
    }

    private static AuthenticatedUser autorizar(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Referrer-Policy", "no-referrer");
        var usuario = WebSession.current(request);
        if (usuario == null) {
            response.sendError(401);
            return null;
        }
        if (usuario.role() != Role.ADMIN) {
            response.sendError(403);
            return null;
        }
        request.setAttribute("csrfToken", WebSession.csrfToken(request.getSession(false)));
        return usuario;
    }

    private static int idPaciente(HttpServletRequest request) {
        int id = Integer.parseInt(request.getParameter("paciente"));
        if (id < 1) throw new IllegalArgumentException();
        return id;
    }

    private void mostrar(HttpServletRequest request, HttpServletResponse response, AuthenticatedUser admin, int paciente)
            throws ServletException, IOException {
        request.setAttribute("ficha", service.consultar(admin, paciente));
        request.setAttribute("pacienteId", paciente);
        forward(request, response);
    }

    private static void forward(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/pacientes/invitacion.jsp").forward(request, response);
    }

    @Override
    public void destroy() {
        if (dao != null) dao.close();
    }
}
