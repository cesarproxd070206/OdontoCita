package pe.odontocita.seguridad;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import pe.odontocita.negocio.AutenticacionNegocio;
import pe.odontocita.negocio.NegocioException;

/** RF01: iniciar sesión. */
@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private final AutenticacionNegocio autenticacion = new AutenticacionNegocio();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession sesion = request.getSession(false);
        if (sesion != null && sesion.getAttribute(UsuarioSesion.ATRIBUTO) != null) {
            response.sendRedirect(request.getContextPath() + "/inicio");  // ya inició sesión
            return;
        }
        if (request.getParameter("revocada") != null) {
            request.setAttribute("error", "Tu cuenta o tus permisos cambiaron. Consulta con el administrador antes de volver a entrar.");
        } else if (request.getParameter("salio") != null) {
            request.setAttribute("aviso", "Cerraste sesión correctamente.");
        } else if (request.getParameter("vencio") != null) {
            request.setAttribute("error", "La página estuvo abierta mucho tiempo. Vuelve a escribir tus datos.");
        }
        mostrar(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String username = request.getParameter("username");
        try {
            UsuarioSesion usuario = autenticacion.autenticar(username, request.getParameter("password"));

            HttpSession sesion = request.getSession();
            String destino = (String) sesion.getAttribute(FiltroAcceso.DESTINO);
            sesion.removeAttribute(FiltroAcceso.DESTINO);

            // Nuevo ID de sesión: un ID que alguien conociera de antes deja de servir (fijación de sesión)
            request.changeSessionId();
            sesion.setAttribute(UsuarioSesion.ATRIBUTO, usuario);
            Csrf.nuevo(sesion);

            // Solo se vuelve a rutas propias de la aplicación, nunca a otro sitio
            boolean destinoValido = destino != null && destino.startsWith("/") && !destino.startsWith("//");
            response.sendRedirect(request.getContextPath() + (destinoValido ? destino : "/inicio"));
        } catch (NegocioException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("username", username);
            mostrar(request, response);
        }
    }

    private void mostrar(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/vistas/login.jsp").forward(request, response);
    }
}
