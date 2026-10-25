package pe.odontocita.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import pe.odontocita.dao.PanelDAO;
import pe.odontocita.modelo.EstadoCita;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Reloj;

/** RF02: panel de inicio con las cifras que le sirven a cada rol. */
@WebServlet("/inicio")
public class InicioServlet extends HttpServlet {

    private final PanelDAO panel = new PanelDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UsuarioSesion usuario = (UsuarioSesion) request.getSession().getAttribute(UsuarioSesion.ATRIBUTO);
        LocalDate hoy = Reloj.hoy();
        // El odontólogo ve solo lo suyo; admin y recepción ven todo el consultorio
        Integer idOdontologo = usuario.isOdontologo() ? usuario.getIdOdontologo() : null;

        request.setAttribute("hoy", Reloj.fechaLarga(hoy));  // "Sábado 24 de octubre de 2026"
        request.setAttribute("programadasHoy", panel.contarCitas(hoy, EstadoCita.PROGRAMADA, idOdontologo));
        request.setAttribute("atendidasHoy", panel.contarCitas(hoy, EstadoCita.ATENDIDA, idOdontologo));
        request.setAttribute("citasHoy", panel.citasDelDia(hoy, idOdontologo));

        if (!usuario.isOdontologo()) {
            request.setAttribute("pacientes", panel.pacientesActivos());
            request.setAttribute("porCobrar", panel.atencionesPorCobrar());
        }
        if (usuario.isAdmin()) {
            request.setAttribute("ingresosMes", panel.ingresosDelMes(YearMonth.from(hoy)));
        }
        request.getRequestDispatcher("/WEB-INF/vistas/inicio.jsp").forward(request, response);
    }
}
