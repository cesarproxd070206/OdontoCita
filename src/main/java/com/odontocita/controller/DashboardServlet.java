package com.odontocita.controller;

import com.odontocita.dao.DashboardDao;
import com.odontocita.security.WebSession;
import com.odontocita.service.CitaService;
import com.odontocita.service.DashboardService;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;

@WebServlet("/dashboard")
public class DashboardServlet extends HttpServlet {

    private final DashboardDao dao;
    private final DashboardService service;

    public DashboardServlet() {
        dao = new DashboardDao();
        service = new DashboardService(dao, Clock.systemUTC());
    }

    DashboardServlet(DashboardService service) {
        dao = null;
        this.service = service;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        var user = WebSession.current(request);
        var session = request.getSession(false);
        if (user == null || session == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        request.setAttribute("username", user.username());
        request.setAttribute("csrfToken", WebSession.csrfToken(session));
        request.setAttribute("canWrite", CitaService.canWrite(user));
        request.setAttribute("currentDate", service.currentDate());
        try {
            request.setAttribute("overview", service.load(user));
        } catch (PersistenceException | IllegalStateException unavailable) {
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        }
        request.getRequestDispatcher("/WEB-INF/views/dashboard.jsp").forward(request, response);
    }

    @Override
    public void destroy() {
        if (dao != null) {
            dao.close();
        }
    }
}
