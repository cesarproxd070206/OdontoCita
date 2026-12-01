package pe.odontocita.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import pe.odontocita.negocio.AccesoDenegadoException;
import pe.odontocita.negocio.FormularioPaciente;
import pe.odontocita.negocio.NegocioException;
import pe.odontocita.negocio.PacienteNegocio;
import pe.odontocita.negocio.PlanNegocio;
import pe.odontocita.negocio.ValidacionException;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Reloj;

/**
 * RF07: módulo de pacientes. La acción va en el parámetro "accion":
 *   GET  listar (por defecto) · nuevo · editar · ver
 *   POST guardar · desactivar · activar
 * Después de cada POST se redirige (patrón PRG), así recargar la página no graba dos veces.
 */
@WebServlet("/pacientes")
public class PacienteServlet extends ServletBase {

    private final PacienteNegocio negocio = new PacienteNegocio();
    private final PlanNegocio planes = new PlanNegocio();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UsuarioSesion usuario = usuario(request);
        try {
            switch (accion(request, "listar")) {
                case "nuevo":
                    exigirRecepcion(usuario);
                    formulario(request, response, new FormularioPaciente());
                    break;
                case "editar":
                    exigirRecepcion(usuario);
                    formulario(request, response, FormularioPaciente.de(negocio.obtener(entero(request, "id"), usuario)));
                    break;
                case "ver":
                    int id = entero(request, "id");
                    request.setAttribute("paciente", negocio.obtener(id, usuario));
                    request.setAttribute("citas", negocio.historial(id, usuario));
                    request.setAttribute("puedeEditar", negocio.puedeEditar(usuario));
                    request.setAttribute("planes", planes.dePaciente(id, usuario));
                    request.setAttribute("puedeCrearPlan", planes.puedeCrear(usuario));
                    request.setAttribute("hoy", Reloj.hoy());
                    mostrar(request, response, "paciente/ver.jsp");
                    break;
                default:
                    listar(request, response, usuario);
            }
        } catch (AccesoDenegadoException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (NegocioException e) {
            error(request, e.getMessage());
            ir(request, response, "/pacientes");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UsuarioSesion usuario = usuario(request);
        try {
            switch (accion(request, "")) {
                case "guardar":
                    guardar(request, response, usuario);
                    break;
                case "desactivar":
                case "activar":
                    int id = entero(request, "id");
                    boolean activar = "activar".equals(accion(request, ""));
                    try {
                        negocio.cambiarEstado(id, activar, usuario);
                        exito(request, activar ? "Paciente activado." : "Paciente desactivado.");
                    } catch (NegocioException e) {
                        error(request, e.getMessage());
                    }
                    ir(request, response, "/pacientes?accion=ver&id=" + id);
                    break;
                default:
                    response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            }
        } catch (AccesoDenegadoException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private void listar(HttpServletRequest request, HttpServletResponse response, UsuarioSesion usuario)
            throws ServletException, IOException {
        String buscar = request.getParameter("q") == null ? "" : request.getParameter("q").trim();
        String estado = request.getParameter("estado");
        if (!"inactivos".equals(estado) && !"todos".equals(estado)) {
            estado = "activos";  // valor por defecto, también si en la URL viene uno inventado
        }
        request.setAttribute("q", buscar);
        request.setAttribute("estado", estado);
        request.setAttribute("pagina", negocio.buscar(buscar, estado, numeroDePagina(request), usuario));
        request.setAttribute("puedeEditar", negocio.puedeEditar(usuario));
        mostrar(request, response, "paciente/lista.jsp");
    }

    private void guardar(HttpServletRequest request, HttpServletResponse response, UsuarioSesion usuario)
            throws ServletException, IOException {
        FormularioPaciente formulario = FormularioPaciente.desde(request.getParameterMap());
        try {
            int id = negocio.guardar(formulario, usuario);
            exito(request, formulario.isNuevo() ? "Paciente registrado." : "Cambios guardados.");
            ir(request, response, "/pacientes?accion=ver&id=" + id);
        } catch (ValidacionException e) {
            // Se vuelve al formulario con lo que escribió y un mensaje junto a cada campo con error
            request.setAttribute("errores", e.getErrores());
            formulario(request, response, formulario);
        } catch (NegocioException e) {
            error(request, e.getMessage());
            ir(request, response, "/pacientes");
        }
    }

    private void formulario(HttpServletRequest request, HttpServletResponse response, FormularioPaciente f)
            throws ServletException, IOException {
        request.setAttribute("f", f);
        request.setAttribute("hoyIso", Reloj.hoy().toString());  // tope del calendario de nacimiento
        mostrar(request, response, "paciente/formulario.jsp");
    }

    private void exigirRecepcion(UsuarioSesion usuario) {
        if (!negocio.puedeEditar(usuario)) {
            throw new AccesoDenegadoException();
        }
    }
}
