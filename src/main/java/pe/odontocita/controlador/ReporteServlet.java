package pe.odontocita.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import pe.odontocita.negocio.AccesoDenegadoException;
import pe.odontocita.negocio.NegocioException;
import pe.odontocita.negocio.ReglasCita;
import pe.odontocita.negocio.ReporteNegocio;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Reloj;

/**
 * RF14–RF15: reportes PDF. Solo entran admin y recepción (FiltroAcceso).
 *   GET filtros (por defecto) · agenda (?fecha=&odontologo=) · ingresos (?mes=2026-10)
 * Son consultas: van por GET, así la URL del PDF se puede volver a abrir.
 */
@WebServlet("/reportes")
public class ReporteServlet extends ServletBase {

    private final ReporteNegocio negocio = new ReporteNegocio();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UsuarioSesion usuario = usuario(request);
        try {
            switch (accion(request, "filtros")) {
                case "agenda":
                    LocalDate fecha = ReglasCita.fecha(valor(request, "fecha"));
                    if (fecha == null) {
                        throw new NegocioException("Elige la fecha de la agenda.");
                    }
                    String odontologo = valor(request, "odontologo");
                    Integer idOdontologo = odontologo.isEmpty() ? null : Integer.valueOf(odontologo);
                    enviarPdf(response, "agenda-" + fecha, negocio.agenda(fecha, idOdontologo, usuario));
                    break;
                case "ingresos":
                    YearMonth mes = mes(valor(request, "mes"));
                    enviarPdf(response, "ingresos-" + mes, negocio.ingresos(mes, usuario));
                    break;
                default:
                    request.setAttribute("odontologos", negocio.odontologos(usuario));
                    request.setAttribute("puedeVerIngresos", negocio.puedeVerIngresos(usuario));
                    request.setAttribute("hoyIso", Reloj.hoy().toString());
                    request.setAttribute("mesIso", YearMonth.from(Reloj.hoy()).toString());
                    mostrar(request, response, "reporte/filtros.jsp");
            }
        } catch (AccesoDenegadoException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (NegocioException e) {
            error(request, e.getMessage());
            ir(request, response, "/reportes");
        }
    }

    /** "2026-10" -> octubre de 2026. */
    private static YearMonth mes(String texto) {
        try {
            return YearMonth.parse(texto);
        } catch (DateTimeParseException e) {
            throw new NegocioException("Elige el mes del reporte.");
        }
    }

}
