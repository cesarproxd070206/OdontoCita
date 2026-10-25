package pe.odontocita.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Mensaje;

/** Lo que todos los Servlets de mantenimiento usan igual. */
public abstract class ServletBase extends HttpServlet {

    protected static UsuarioSesion usuario(HttpServletRequest request) {
        return (UsuarioSesion) request.getSession().getAttribute(UsuarioSesion.ATRIBUTO);
    }

    /** La acción pedida (?accion=...), o la que se indique por defecto. */
    protected static String accion(HttpServletRequest request, String porDefecto) {
        String accion = request.getParameter("accion");
        return accion == null || accion.isBlank() ? porDefecto : accion;
    }

    /** El parámetro como número. Si no es un número lanza NumberFormatException (el Servlet responde 404). */
    protected static int entero(HttpServletRequest request, String parametro) {
        return Integer.parseInt(request.getParameter(parametro));
    }

    /** El parámetro sin espacios de más, o "" si no vino. */
    protected static String valor(HttpServletRequest request, String parametro) {
        String valor = request.getParameter(parametro);
        return valor == null ? "" : valor.trim();
    }

    /**
     * Responde con un PDF. "inline": el navegador lo abre en una pestaña y desde ahí se imprime o se guarda.
     * El nombre lo arma el Servlet solo con números y guiones (nunca con lo que escribió el usuario).
     */
    protected static void enviarPdf(HttpServletResponse response, String nombre, byte[] pdf) throws IOException {
        response.setContentType("application/pdf");
        response.setContentLength(pdf.length);
        response.setHeader("Content-Disposition", "inline; filename=\"" + nombre + ".pdf\"");
        response.getOutputStream().write(pdf);
    }

    /** ?pagina=N de las listas; sin número, o con uno mal escrito, la primera. */
    protected static int numeroDePagina(HttpServletRequest request) {
        try {
            return Integer.parseInt(request.getParameter("pagina"));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    protected static void mostrar(HttpServletRequest request, HttpServletResponse response, String vista)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/vistas/" + vista).forward(request, response);
    }

    /** Redirige dentro de la aplicación (patrón PRG). */
    protected static void ir(HttpServletRequest request, HttpServletResponse response, String ruta) throws IOException {
        response.sendRedirect(request.getContextPath() + ruta);
    }

    protected static void exito(HttpServletRequest request, String texto) {
        Mensaje.exito(request.getSession(), texto);
    }

    protected static void error(HttpServletRequest request, String texto) {
        Mensaje.error(request.getSession(), texto);
    }
}
