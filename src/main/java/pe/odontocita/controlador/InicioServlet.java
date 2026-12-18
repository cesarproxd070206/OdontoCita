package pe.odontocita.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import pe.odontocita.negocio.PanelNegocio;
import pe.odontocita.util.Reloj;

/** RF02: panel de inicio con las cifras que le sirven a cada rol. */
@WebServlet("/inicio")
public class InicioServlet extends ServletBase {

    private final PanelNegocio negocio = new PanelNegocio();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("hoy", Reloj.fechaLarga(Reloj.hoy()));  // "Sábado 24 de octubre de 2026"
        request.setAttribute("ahora", Reloj.ahora());  // para saber qué citas ya se pueden atender (RN04)
        for (Map.Entry<String, Object> dato : negocio.datos(usuario(request)).entrySet()) {
            request.setAttribute(dato.getKey(), dato.getValue());
        }
        mostrar(request, response, "inicio.jsp");
    }
}
