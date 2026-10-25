package pe.odontocita.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import pe.odontocita.dao.PanelDAO;
import pe.odontocita.modelo.EstadoCita;
import pe.odontocita.seguridad.UsuarioSesion;

/** RF02: panel de inicio con las cifras que le sirven a cada rol. */
@WebServlet("/inicio")
public class InicioServlet extends HttpServlet {

    private static final DateTimeFormatter FECHA_LARGA =
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-PE"));

    private final PanelDAO panel = new PanelDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UsuarioSesion usuario = (UsuarioSesion) request.getSession().getAttribute(UsuarioSesion.ATRIBUTO);
        LocalDate hoy = LocalDate.now();
        // El odontólogo ve solo lo suyo; admin y recepción ven todo el consultorio
        Integer idOdontologo = usuario.isOdontologo() ? usuario.getIdOdontologo() : null;

        String fecha = hoy.format(FECHA_LARGA);  // "sábado 24 de octubre de 2026"
        request.setAttribute("hoy", Character.toUpperCase(fecha.charAt(0)) + fecha.substring(1));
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
