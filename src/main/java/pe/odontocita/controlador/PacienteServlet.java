package pe.odontocita.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import pe.odontocita.modelo.Paciente;
import pe.odontocita.negocio.AccesoDenegadoException;
import pe.odontocita.negocio.FormularioPaciente;
import pe.odontocita.negocio.NegocioException;
import pe.odontocita.negocio.PacienteNegocio;
import pe.odontocita.negocio.ValidacionException;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Mensaje;
import pe.odontocita.util.Reloj;

/**
 * RF07: módulo de pacientes. La acción va en el parámetro "accion":
 *   GET  listar (por defecto) · nuevo · editar · ver
 *   POST guardar · desactivar · activar
 * Después de cada POST se redirige (patrón PRG), así recargar la página no graba dos veces.
 */
@WebServlet("/pacientes")
public class PacienteServlet extends HttpServlet {

    private static final String VISTAS = "/WEB-INF/vistas/paciente/";

    private final PacienteNegocio negocio = new PacienteNegocio();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UsuarioSesion usuario = usuario(request);
        String accion = request.getParameter("accion") == null ? "listar" : request.getParameter("accion");
        try {
            switch (accion) {
                case "nuevo":
                    if (!negocio.puedeEditar(usuario)) {
                        throw new AccesoDenegadoException();
                    }
                    mostrarFormulario(request, response, new FormularioPaciente());
                    break;
                case "editar":
                    if (!negocio.puedeEditar(usuario)) {
                        throw new AccesoDenegadoException();
                    }
                    Paciente aEditar = negocio.obtener(id(request), usuario);
                    mostrarFormulario(request, response, FormularioPaciente.de(aEditar));
                    break;
                case "ver":
                    int id = id(request);
                    request.setAttribute("paciente", negocio.obtener(id, usuario));
                    request.setAttribute("citas", negocio.historial(id, usuario));
                    request.setAttribute("puedeEditar", negocio.puedeEditar(usuario));
                    request.getRequestDispatcher(VISTAS + "ver.jsp").forward(request, response);
                    break;
                default:
                    listar(request, response, usuario);
            }
        } catch (AccesoDenegadoException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (NegocioException e) {
            Mensaje.error(request.getSession(), e.getMessage());
            response.sendRedirect(request.getContextPath() + "/pacientes");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UsuarioSesion usuario = usuario(request);
        String accion = request.getParameter("accion") == null ? "" : request.getParameter("accion");
        try {
            switch (accion) {
                case "guardar":
                    guardar(request, response, usuario);
                    break;
                case "desactivar":
                case "activar":
                    int id = id(request);
                    try {
                        negocio.cambiarEstado(id, "activar".equals(accion), usuario);
                        Mensaje.exito(request.getSession(),
                                "activar".equals(accion) ? "Paciente activado." : "Paciente desactivado.");
                    } catch (NegocioException e) {
                        Mensaje.error(request.getSession(), e.getMessage());
                    }
                    response.sendRedirect(request.getContextPath() + "/pacientes?accion=ver&id=" + id);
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
        int pagina;
        try {
            pagina = Integer.parseInt(request.getParameter("pagina"));
        } catch (NumberFormatException e) {
            pagina = 1;  // sin número, o con un número mal escrito: primera página
        }
        request.setAttribute("q", buscar);
        request.setAttribute("estado", estado);
        request.setAttribute("pagina", negocio.buscar(buscar, estado, pagina, usuario));
        request.setAttribute("puedeEditar", negocio.puedeEditar(usuario));
        request.getRequestDispatcher(VISTAS + "lista.jsp").forward(request, response);
    }

    private void guardar(HttpServletRequest request, HttpServletResponse response, UsuarioSesion usuario)
            throws ServletException, IOException {
        FormularioPaciente formulario = FormularioPaciente.desde(request.getParameterMap());
        try {
            int id = negocio.guardar(formulario, usuario);
            Mensaje.exito(request.getSession(), formulario.isNuevo() ? "Paciente registrado." : "Cambios guardados.");
            response.sendRedirect(request.getContextPath() + "/pacientes?accion=ver&id=" + id);
        } catch (ValidacionException e) {
            // Se vuelve al formulario con lo que escribió y un mensaje junto a cada campo con error
            request.setAttribute("errores", e.getErrores());
            mostrarFormulario(request, response, formulario);
        } catch (NegocioException e) {
            Mensaje.error(request.getSession(), e.getMessage());
            response.sendRedirect(request.getContextPath() + "/pacientes");
        }
    }

    private void mostrarFormulario(HttpServletRequest request, HttpServletResponse response, FormularioPaciente f)
            throws ServletException, IOException {
        request.setAttribute("f", f);
        request.setAttribute("hoyIso", Reloj.hoy().toString());  // tope del calendario de nacimiento
        request.getRequestDispatcher(VISTAS + "formulario.jsp").forward(request, response);
    }

    private static int id(HttpServletRequest request) {
        return Integer.parseInt(request.getParameter("id"));
    }

    private static UsuarioSesion usuario(HttpServletRequest request) {
        return (UsuarioSesion) request.getSession().getAttribute(UsuarioSesion.ATRIBUTO);
    }
}
