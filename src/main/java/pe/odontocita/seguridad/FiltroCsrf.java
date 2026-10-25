package pe.odontocita.seguridad;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Objects;

/**
 * Primer filtro: deja el código CSRF disponible para los JSP (${csrf}) y
 * rechaza con 403 cualquier POST que no traiga el código correcto.
 * El orden de los filtros está en web.xml.
 */
@WebFilter(filterName = "FiltroCsrf")
public class FiltroCsrf implements Filter {

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain cadena)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        String ruta = request.getServletPath() + Objects.toString(request.getPathInfo(), "");

        if (ruta.startsWith("/webjars/") || ruta.startsWith("/assets/")) {
            cadena.doFilter(req, res);  // archivos estáticos: no necesitan sesión
            return;
        }

        String codigo = Csrf.de(request.getSession());
        request.setAttribute(Csrf.ATRIBUTO, codigo);

        if ("POST".equalsIgnoreCase(request.getMethod())) {
            String enviado = Objects.toString(request.getParameter(Csrf.PARAMETRO), "");
            // Comparación de tiempo constante: no deja adivinar el código letra por letra
            if (!MessageDigest.isEqual(codigo.getBytes(StandardCharsets.UTF_8), enviado.getBytes(StandardCharsets.UTF_8))) {
                if ("/login".equals(ruta)) {
                    // Lo normal aquí es que la sesión venció con el login abierto: se vuelve a mostrar con un aviso
                    response.sendRedirect(request.getContextPath() + "/login?vencio");
                } else {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN);
                }
                return;
            }
        }
        cadena.doFilter(req, res);
    }
}
