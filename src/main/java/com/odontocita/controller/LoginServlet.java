package com.odontocita.controller;

import com.odontocita.dao.UsuarioDao;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.LoginThrottle;
import com.odontocita.security.Role;
import com.odontocita.security.WebSession;
import com.odontocita.service.AuthenticationService;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Optional;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private final UsuarioDao dao;
    private final AuthenticationService authentication;
    private final LoginThrottle throttle = new LoginThrottle(Clock.systemUTC());

    public LoginServlet() {
        dao = new UsuarioDao();
        authentication = new AuthenticationService(dao::findByUsername, id -> dao.findActivePatientName(id).isPresent());
    }

    LoginServlet(AuthenticationService authentication) {
        this.dao = null;
        this.authentication = authentication;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        var current = WebSession.current(request);
        if (current != null) {
            response.sendRedirect(request.getContextPath() + landing(current));
            return;
        }
        showForm(request, response, HttpServletResponse.SC_OK, null);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding(StandardCharsets.UTF_8);
        if (!WebSession.validCsrf(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        var current = WebSession.current(request);
        if (current != null) {
            redirectAfterLogin(request, response, current);
            return;
        }
        if (!throttle.allow(request.getRemoteAddr())) {
            response.setHeader("Retry-After", Integer.toString(LoginThrottle.WINDOW_SECONDS));
            showForm(request, response, 429, "Demasiados intentos. Inténtalo de nuevo en unos minutos.");
            return;
        }

        Optional<AuthenticatedUser> user;
        try {
            user = authentication.authenticate(request.getParameter("username"), request.getParameter("password"));
        } catch (PersistenceException | IllegalStateException unavailable) {
            getServletContext().log("OdontoCita: el servicio de autenticación no está disponible.");
            showForm(request, response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "El acceso no está disponible en este momento.");
            return;
        }
        if (user.isEmpty()) {
            showForm(request, response, HttpServletResponse.SC_UNAUTHORIZED, "Usuario o contraseña incorrectos.");
            return;
        }
        WebSession.signIn(request, user.get());
        redirectAfterLogin(request, response, user.get());
    }

    private static void redirectAfterLogin(HttpServletRequest request, HttpServletResponse response, AuthenticatedUser user)
            throws IOException {
        response.sendRedirect(request.getContextPath() + landing(user), HttpServletResponse.SC_SEE_OTHER);
    }

    private static String landing(AuthenticatedUser user) {
        return user.role() == Role.PACIENTE ? "/portal" : "/dashboard";
    }

    private void showForm(HttpServletRequest request, HttpServletResponse response, int status, String error)
            throws ServletException, IOException {
        response.setStatus(status);
        request.setAttribute("csrfToken", WebSession.csrfToken(request.getSession()));
        request.setAttribute("loginError", error);
        request.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(request, response);
    }

    @Override
    public void destroy() {
        if (dao != null) {
            dao.close();
        }
    }
}
