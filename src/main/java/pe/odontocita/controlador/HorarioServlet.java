package pe.odontocita.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import pe.odontocita.modelo.Odontologo;
import pe.odontocita.negocio.AccesoDenegadoException;
import pe.odontocita.negocio.Formulario;
import pe.odontocita.negocio.HorarioNegocio;
import pe.odontocita.negocio.NegocioException;
import pe.odontocita.negocio.OdontologoNegocio;
import pe.odontocita.negocio.ValidacionException;

/**
 * RF05: horarios de un odontólogo, en una sola página (lista + formulario para agregar).
 * GET ?odontologo=ID   POST agregar · activar · desactivar
 */
@WebServlet("/admin/horarios")
public class HorarioServlet extends ServletBase {

    private final HorarioNegocio negocio = new HorarioNegocio();
    private final OdontologoNegocio odontologos = new OdontologoNegocio();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            if (request.getParameter("odontologo") == null) {
                ir(request, response, "/admin/odontologos");  // primero se elige al odontólogo
                return;
            }
            pagina(request, response, entero(request, "odontologo"), new Formulario());
        } catch (AccesoDenegadoException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (NegocioException e) {
            error(request, e.getMessage());
            ir(request, response, "/admin/odontologos");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int idOdontologo;
        try {
            idOdontologo = entero(request, "odontologo");
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        String volver = "/admin/horarios?odontologo=" + idOdontologo;
        try {
            switch (accion(request, "")) {
                case "agregar":
                    Formulario f = Formulario.desde(request.getParameterMap());
                    try {
                        negocio.agregar(idOdontologo, f, usuario(request));
                        exito(request, "Horario agregado.");
                        ir(request, response, volver);
                    } catch (ValidacionException e) {
                        request.setAttribute("errores", e.getErrores());
                        pagina(request, response, idOdontologo, f);
                    }
                    break;
                case "activar":
                case "desactivar":
                    boolean activar = "activar".equals(accion(request, ""));
                    negocio.cambiarEstado(entero(request, "id"), activar, usuario(request));
                    exito(request, activar ? "Horario activado." : "Horario desactivado.");
                    ir(request, response, volver);
                    break;
                default:
                    response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            }
        } catch (AccesoDenegadoException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (NegocioException e) {
            error(request, e.getMessage());
            ir(request, response, volver);
        }
    }

    private void pagina(HttpServletRequest request, HttpServletResponse response, int idOdontologo, Formulario f)
            throws ServletException, IOException {
        Odontologo o = odontologos.obtener(idOdontologo, usuario(request));
        request.setAttribute("odontologo", o);
        request.setAttribute("horarios", negocio.deOdontologo(idOdontologo, usuario(request)));
        request.setAttribute("f", f);
        mostrar(request, response, "admin/horarios.jsp");
    }
}
