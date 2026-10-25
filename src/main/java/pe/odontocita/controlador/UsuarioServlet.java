package pe.odontocita.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import pe.odontocita.negocio.AccesoDenegadoException;
import pe.odontocita.negocio.Formulario;
import pe.odontocita.negocio.NegocioException;
import pe.odontocita.negocio.UsuarioNegocio;
import pe.odontocita.negocio.ValidacionException;

/**
 * RF03: cuentas de usuario.
 * GET listar · nuevo · clave (restablecer contraseña)   POST crear · clave · activar · desactivar
 */
@WebServlet("/admin/usuarios")
public class UsuarioServlet extends ServletBase {

    private static final String RUTA = "/admin/usuarios";
    private final UsuarioNegocio negocio = new UsuarioNegocio();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            switch (accion(request, "listar")) {
                case "nuevo":
                    request.setAttribute("f", new Formulario());
                    mostrar(request, response, "admin/usuario-form.jsp");
                    break;
                case "clave":
                    request.setAttribute("cuenta", negocio.obtener(entero(request, "id"), usuario(request)));
                    mostrar(request, response, "admin/usuario-clave.jsp");
                    break;
                default:
                    request.setAttribute("usuarios", negocio.listar(usuario(request)));
                    request.setAttribute("nombres", negocio.nombresDeOdontologos(usuario(request)));
                    request.setAttribute("roles", negocio.roles(usuario(request)));
                    mostrar(request, response, "admin/usuario-lista.jsp");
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
                case "crear":
                    Formulario f = Formulario.desde(request.getParameterMap());
                    try {
                        negocio.crear(f, usuario(request));
                        exito(request, "Usuario creado.");
                        ir(request, response, RUTA);
                    } catch (ValidacionException e) {
                        request.setAttribute("errores", e.getErrores());
                        request.setAttribute("f", f);
                        mostrar(request, response, "admin/usuario-form.jsp");
                    }
                    break;
                case "clave":
                    int id = entero(request, "id");
                    try {
                        negocio.restablecerClave(id, Formulario.desde(request.getParameterMap()), usuario(request));
                        exito(request, "Contraseña cambiada. Comunícasela al usuario en persona.");
                        ir(request, response, RUTA);
                    } catch (ValidacionException e) {
                        request.setAttribute("errores", e.getErrores());
                        request.setAttribute("cuenta", negocio.obtener(id, usuario(request)));
                        mostrar(request, response, "admin/usuario-clave.jsp");
                    }
                    break;
                case "activar":
                case "desactivar":
                    boolean activar = "activar".equals(accion(request, ""));
                    negocio.cambiarEstado(entero(request, "id"), activar, usuario(request));
                    exito(request, activar ? "Usuario activado." : "Usuario desactivado.");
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
}
