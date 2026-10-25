package pe.odontocita.seguridad;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Objects;

/**
 * Segundo filtro: control de acceso en el servidor (RNF03).
 *  - Sin sesión: lleva al login y recuerda a dónde quería ir.
 *  - Con sesión pero sin permiso para el módulo: 403.
 * Ocultar un botón del menú no basta; aquí se bloquea aunque escriban la dirección a mano.
 */
@WebFilter(filterName = "FiltroAcceso")
public class FiltroAcceso implements Filter {

    static final String DESTINO = "destino";

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain cadena)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        // getServletPath ya viene normalizado por Tomcat: "/admin/../pagos" llega como "/pagos"
        String ruta = request.getServletPath() + Objects.toString(request.getPathInfo(), "");

        if (Permisos.esPublica(ruta)) {
            cadena.doFilter(req, res);
            return;
        }

        HttpSession sesion = request.getSession(false);
        UsuarioSesion usuario = sesion == null ? null : (UsuarioSesion) sesion.getAttribute(UsuarioSesion.ATRIBUTO);

        if (usuario == null) {
            if ("GET".equalsIgnoreCase(request.getMethod()) && ruta.length() > 1) {
                String consulta = request.getQueryString();
                request.getSession().setAttribute(DESTINO, consulta == null ? ruta : ruta + "?" + consulta);
            }
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        if (!Permisos.permitido(ruta, usuario.getRol())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        // Páginas privadas: el navegador no las guarda, así "Atrás" después de salir no muestra datos
        response.setHeader("Cache-Control", "no-store");
        cadena.doFilter(req, res);
    }
}
