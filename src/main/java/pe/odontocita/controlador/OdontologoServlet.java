package pe.odontocita.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import pe.odontocita.modelo.Odontologo;
import pe.odontocita.negocio.AccesoDenegadoException;
import pe.odontocita.negocio.Formulario;
import pe.odontocita.negocio.NegocioException;
import pe.odontocita.negocio.OdontologoNegocio;
import pe.odontocita.negocio.ValidacionException;

/** RF04: odontólogos (y su cuenta). GET listar · nuevo · editar   POST guardar · activar · desactivar */
@WebServlet("/admin/odontologos")
public class OdontologoServlet extends ServletBase {

    private static final String RUTA = "/admin/odontologos";
    private final OdontologoNegocio negocio = new OdontologoNegocio();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            switch (accion(request, "listar")) {
                case "nuevo":
                    formulario(request, response, new Formulario());
                    break;
                case "editar":
                    Odontologo o = negocio.obtener(entero(request, "id"), usuario(request));
                    formulario(request, response, new Formulario()
                            .poner("id", String.valueOf(o.getId()))
                            .poner("nombres", o.getNombres())
                            .poner("apellidos", o.getApellidos())
                            .poner("cop", o.getCop())
                            .poner("especialidad", String.valueOf(o.getEspecialidad().getId()))
                            .poner("username", o.getUsuario().getUsername()));
                    break;
                default:
                    request.setAttribute("odontologos", negocio.listar(usuario(request)));
                    mostrar(request, response, "admin/odontologo-lista.jsp");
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
                        exito(request, f.isNuevo() ? "Odontólogo registrado con su cuenta de acceso." : "Cambios guardados.");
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
                    exito(request, activar ? "Odontólogo activado." : "Odontólogo desactivado.");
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
        request.setAttribute("especialidades", negocio.especialidades(usuario(request)));
        mostrar(request, response, "admin/odontologo-form.jsp");
    }
}
