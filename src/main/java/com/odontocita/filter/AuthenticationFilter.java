package com.odontocita.filter;

import com.odontocita.security.Role;
import com.odontocita.security.WebSession;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@WebFilter("/*")
public class AuthenticationFilter implements Filter {

    private static final Pattern PUBLIC_ASSET = Pattern.compile("/assets/(css|js|img)/[^/]+");
    private static final Set<Role> STAFF = Set.of(Role.ADMIN, Role.RECEPCION, Role.ODONTOLOGO);
    private static final Map<String, Set<Role>> PRIVATE_ROLES = Map.ofEntries(
            Map.entry("/dashboard", STAFF),
            Map.entry("/pacientes", STAFF),
            Map.entry("/citas", STAFF),
            Map.entry("/atenciones", STAFF),
            Map.entry("/tratamientos", EnumSet.of(Role.ADMIN)),
            Map.entry("/invitaciones-paciente", EnumSet.of(Role.ADMIN)),
            Map.entry("/odontologos", STAFF),
            Map.entry("/horarios", STAFF),
            Map.entry("/portal", EnumSet.of(Role.PACIENTE)),
            Map.entry("/logout", EnumSet.of(Role.ADMIN, Role.RECEPCION, Role.ODONTOLOGO, Role.PACIENTE)));

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        var http = (HttpServletRequest) request;
        var result = (HttpServletResponse) response;
        String path = http.getServletPath() + (http.getPathInfo() == null ? "" : http.getPathInfo());
        boolean reads = "GET".equals(http.getMethod()) || "HEAD".equals(http.getMethod());

        if (reads && (path.isEmpty() || "/".equals(path) || PUBLIC_ASSET.matcher(path).matches())) {
            chain.doFilter(request, response);
            return;
        }
        result.setHeader("Cache-Control", "no-store");
        if ("/login".equals(path) || "/activar-cuenta".equals(path)) {
            chain.doFilter(request, response);
            return;
        }
        var user = WebSession.current(http);
        if (user == null) {
            result.setHeader("Vary", "Accept");
            if (reads && !path.equals("/api") && !path.startsWith("/api/") && acceptsHtml(http.getHeader("Accept"))) {
                result.sendRedirect(http.getContextPath() + "/login");
            } else {
                result.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            }
            return;
        }
        if (!PRIVATE_ROLES.getOrDefault(path, Set.of()).contains(user.role())) {
            result.setStatus(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean acceptsHtml(String accept) {
        if (accept == null) {
            return false;
        }
        for (String item : accept.split(",")) {
            String[] parts = item.strip().split("\\s*;\\s*");
            if (!"text/html".equalsIgnoreCase(parts[0]) && !"application/xhtml+xml".equalsIgnoreCase(parts[0])) {
                continue;
            }
            for (int i = 1; i < parts.length; i++) {
                if (parts[i].matches("(?i)q=0(?:\\.0*)?")) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }
}
