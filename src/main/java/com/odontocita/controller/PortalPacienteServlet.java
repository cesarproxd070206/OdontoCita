package com.odontocita.controller;

import com.odontocita.dao.UsuarioDao;
import com.odontocita.security.Role;
import com.odontocita.security.WebSession;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import java.util.function.IntFunction;

@WebServlet("/portal")
public class PortalPacienteServlet extends HttpServlet {

    private final UsuarioDao dao;
    private final IntFunction<Optional<String>> pacientes;

    public PortalPacienteServlet() {
        dao = new UsuarioDao();
        pacientes = dao::findActivePatientName;
    }

    PortalPacienteServlet(IntFunction<Optional<String>> pacientes) {
        dao = null;
        this.pacientes = pacientes;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        response.setHeader("Cache-Control", "no-store");
        var usuario = WebSession.current(request);
        if (usuario == null) {
            response.sendError(401);
            return;
        }
        if (usuario.role() != Role.PACIENTE) {
            response.sendError(403);
            return;
        }

        Optional<String> paciente;
        try {
            paciente = pacientes.apply(usuario.id());
        } catch (PersistenceException | IllegalStateException unavailable) {
            response.sendError(503, "El portal no está disponible en este momento.");
            return;
        }
        if (paciente.isEmpty()) {
            WebSession.signOut(request);
            response.sendError(403, "La cuenta no tiene acceso al portal.");
            return;
        }
        request.setAttribute("patientName", paciente.get());
        request.setAttribute("csrfToken", WebSession.csrfToken(request.getSession(false)));
        request.getRequestDispatcher("/WEB-INF/views/portal/dashboard.jsp").forward(request, response);
    }

    @Override
    public void destroy() {
        if (dao != null) dao.close();
    }
}
