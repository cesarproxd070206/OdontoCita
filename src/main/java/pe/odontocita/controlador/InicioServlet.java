package pe.odontocita.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import pe.odontocita.dao.PanelDAO;

/** Panel de inicio. En la parte 2 mostrará cifras distintas según el rol. */
@WebServlet("/inicio")
public class InicioServlet extends HttpServlet {

    private final PanelDAO panel = new PanelDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("pacientes", panel.pacientesActivos());
        request.setAttribute("citasHoy", panel.citasProgramadas(LocalDate.now()));
        request.setAttribute("porCobrar", panel.atencionesPorCobrar());
        request.getRequestDispatcher("/WEB-INF/vistas/inicio.jsp").forward(request, response);
    }
}
