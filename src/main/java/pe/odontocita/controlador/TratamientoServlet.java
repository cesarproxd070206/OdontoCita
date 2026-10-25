package pe.odontocita.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import pe.odontocita.modelo.Tratamiento;
import pe.odontocita.negocio.AccesoDenegadoException;
import pe.odontocita.negocio.Formulario;
import pe.odontocita.negocio.NegocioException;
import pe.odontocita.negocio.TratamientoNegocio;
import pe.odontocita.negocio.ValidacionException;

/** RF06: tratamientos y precios. GET listar · nuevo · editar   POST guardar · activar · desactivar */
@WebServlet("/admin/tratamientos")
public class TratamientoServlet extends ServletBase {

    private static final String RUTA = "/admin/tratamientos";
    private final TratamientoNegocio negocio = new TratamientoNegocio();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            switch (accion(request, "listar")) {
                case "nuevo":
                    formulario(request, response, new Formulario());
                    break;
                case "editar":
                    Tratamiento t = negocio.obtener(entero(request, "id"), usuario(request));
                    formulario(request, response, new Formulario()
                            .poner("id", String.valueOf(t.getId()))
                            .poner("nombre", t.getNombre())
                            .poner("descripcion", t.getDescripcion())
                            .poner("precio", t.getPrecio().toPlainString()));
                    break;
                default:
                    request.setAttribute("tratamientos", negocio.listar(usuario(request)));
                    mostrar(request, response, "admin/tratamiento-lista.jsp");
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
                        exito(request, f.isNuevo() ? "Tratamiento registrado." : "Cambios guardados.");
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
                    exito(request, activar ? "Tratamiento activado." : "Tratamiento desactivado.");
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
        mostrar(request, response, "admin/tratamiento-form.jsp");
    }
}
