package pe.odontocita.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import pe.odontocita.modelo.Especialidad;
import pe.odontocita.negocio.AccesoDenegadoException;
import pe.odontocita.negocio.EspecialidadNegocio;
import pe.odontocita.negocio.Formulario;
import pe.odontocita.negocio.NegocioException;
import pe.odontocita.negocio.ValidacionException;

/** RF04: especialidades. GET listar · nuevo · editar   POST guardar · activar · desactivar */
@WebServlet("/admin/especialidades")
public class EspecialidadServlet extends ServletBase {

    private static final String RUTA = "/admin/especialidades";
    private final EspecialidadNegocio negocio = new EspecialidadNegocio();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            switch (accion(request, "listar")) {
                case "nuevo":
                    formulario(request, response, new Formulario());
                    break;
                case "editar":
                    Especialidad e = negocio.obtener(entero(request, "id"), usuario(request));
                    formulario(request, response, new Formulario()
                            .poner("id", String.valueOf(e.getId()))
                            .poner("nombre", e.getNombre()));
                    break;
                default:
                    request.setAttribute("especialidades", negocio.listar(usuario(request)));
                    mostrar(request, response, "admin/especialidad-lista.jsp");
            }
        } catch (AccesoDenegadoException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (NegocioException e) {
            error(request, e.getMessage());
            ir(request, response, RUTA);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            switch (accion(request, "")) {
                case "guardar":
                    Formulario f = Formulario.desde(request.getParameterMap());
                    try {
                        negocio.guardar(f, usuario(request));
                        exito(request, f.isNuevo() ? "Especialidad registrada." : "Cambios guardados.");
                        ir(request, response, RUTA);
                    } catch (ValidacionException e) {
                        request.setAttribute("errores", e.getErrores());
                        formulario(request, response, f);
                    }
                    break;
                case "activar":
                case "desactivar":
                    boolean activar = "activar".equals(accion(request, ""));
                    negocio.cambiarEstado(entero(request, "id"), activar, usuario(request));
                    exito(request, activar ? "Especialidad activada." : "Especialidad desactivada.");
                    ir(request, response, RUTA);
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
            ir(request, response, RUTA);
        }
    }

    private void formulario(HttpServletRequest request, HttpServletResponse response, Formulario f)
            throws ServletException, IOException {
        request.setAttribute("f", f);
        mostrar(request, response, "admin/especialidad-form.jsp");
    }
}
