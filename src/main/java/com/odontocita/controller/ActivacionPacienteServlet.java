package com.odontocita.controller;

import com.odontocita.dao.InvitacionPacienteDao;
import com.odontocita.security.LoginThrottle;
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
import java.time.Clock;

@WebServlet("/activar-cuenta")
public class ActivacionPacienteServlet extends HttpServlet {

    private static final String ACTIVADA = ActivacionPacienteServlet.class.getName() + ".activada";
    private final InvitacionPacienteDao dao;
    private final InvitacionPacienteService service;
    private final LoginThrottle throttle = new LoginThrottle(Clock.systemUTC());

    public ActivacionPacienteServlet() {
        dao = new InvitacionPacienteDao();
        service = new InvitacionPacienteService(dao);
    }

    ActivacionPacienteServlet(InvitacionPacienteService service) {
        dao = null;
        this.service = service;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        var session = request.getSession();
        synchronized (session) {
            request.setAttribute("activada", session.getAttribute(ACTIVADA));
            session.removeAttribute(ACTIVADA);
        }
        mostrar(request, response, 200, null);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding(StandardCharsets.UTF_8);
        protegerRespuesta(response);
        if (!WebSession.validCsrf(request)) {
            response.sendError(403);
            return;
        }
        if (!throttle.allow(request.getRemoteAddr())) {
            response.setHeader("Retry-After", Integer.toString(LoginThrottle.WINDOW_SECONDS));
            mostrar(request, response, 429, "Demasiados intentos. Inténtalo de nuevo en unos minutos.");
            return;
        }
        try {
            var resultado = service.activar(request.getParameter("codigo"), request.getParameter("usuario"),
                    request.getParameter("password"), request.getParameter("confirmacion"));
            switch (resultado) {
                case COMPLETADA -> {
                    request.getSession().setAttribute(ACTIVADA, true);
                    response.sendRedirect(request.getContextPath() + "/activar-cuenta", 303);
                }
                case CODIGO_INVALIDO -> mostrar(request, response, 422, "No se pudo validar el código de invitación.");
                case USUARIO_DUPLICADO -> mostrar(request, response, 422, "Elige otro nombre de usuario.");
                case USUARIO_INVALIDO -> mostrar(request, response, 422, "Revisa el formato del nombre de usuario.");
                case PASSWORD_INVALIDA -> mostrar(request, response, 422, "Revisa la longitud y la confirmación de la contraseña.");
            }
        } catch (PersistenceException | IllegalStateException unavailable) {
            mostrar(request, response, 503, "La activación no está disponible en este momento.");
        }
    }

    private static void mostrar(HttpServletRequest request, HttpServletResponse response, int status, String error)
            throws ServletException, IOException {
        protegerRespuesta(response);
        response.setStatus(status);
        request.setAttribute("csrfToken", WebSession.csrfToken(request.getSession()));
        request.setAttribute("error", error);
        request.getRequestDispatcher("/WEB-INF/views/activar-cuenta.jsp").forward(request, response);
    }

    private static void protegerRespuesta(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Referrer-Policy", "no-referrer");
    }

    @Override
    public void destroy() {
        if (dao != null) dao.close();
    }
}
