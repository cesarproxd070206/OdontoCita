package pe.odontocita.controlador;

import jakarta.persistence.PersistenceException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import pe.odontocita.modelo.MetodoPago;
import pe.odontocita.modelo.Pago;
import pe.odontocita.negocio.AccesoDenegadoException;
import pe.odontocita.negocio.AtencionNegocio;
import pe.odontocita.negocio.Formulario;
import pe.odontocita.negocio.NegocioException;
import pe.odontocita.negocio.PagoNegocio;
import pe.odontocita.negocio.PagoYaRegistradoException;
import pe.odontocita.negocio.ValidacionException;
import pe.odontocita.seguridad.UsuarioSesion;

/**
 * RF12–RF13: cobros. Solo entran admin y recepción (FiltroAcceso).
 *   GET  pendientes (por defecto) · cobrar (?atencion=) · constancia (?atencion=, PDF)
 *   POST guardar (registra el cobro)
 */
@WebServlet("/pagos")
public class PagoServlet extends ServletBase {

    private final PagoNegocio negocio = new PagoNegocio();
    private final AtencionNegocio atenciones = new AtencionNegocio();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UsuarioSesion usuario = usuario(request);
        try {
            switch (accion(request, "pendientes")) {
                case "cobrar":
                    Formulario f = new Formulario().poner("metodo", MetodoPago.EFECTIVO.name());
                    formulario(request, response, f, entero(request, "atencion"));
                    break;
                case "constancia":
                    int idAtencion = entero(request, "atencion");
                    byte[] pdf = negocio.constancia(idAtencion, usuario);
                    response.setContentType("application/pdf");
                    response.setContentLength(pdf.length);
                    // "inline": el navegador lo abre en una pestaña y desde ahí se imprime o se guarda
                    response.setHeader("Content-Disposition", "inline; filename=\"constancia-atencion-" + idAtencion + ".pdf\"");
                    response.getOutputStream().write(pdf);
                    break;
                default:
                    pendientes(request, response, usuario);
            }
        } catch (AccesoDenegadoException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (PagoYaRegistradoException e) {
            error(request, e.getMessage());
            ir(request, response, "/atenciones?accion=ver&id=" + e.getIdAtencion());
        } catch (NegocioException e) {
            error(request, e.getMessage());
            ir(request, response, "/pagos");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UsuarioSesion usuario = usuario(request);
        if (!"guardar".equals(accion(request, ""))) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        Formulario f = Formulario.desde(request.getParameterMap());
        try {
            int idAtencion = Integer.parseInt(f.get("atencion"));
            try {
                Pago pago = negocio.cobrar(f, usuario);
                exito(request, "Cobro registrado: S/ " + pago.getMonto() + " en " + pago.getMetodo().getTexto().toLowerCase()
                        + ". Ya puedes descargar la constancia.");
                ir(request, response, "/atenciones?accion=ver&id=" + idAtencion);
            } catch (ValidacionException e) {
                request.setAttribute("errores", e.getErrores());
                formulario(request, response, f, idAtencion);
            } catch (PersistenceException e) {
                // T10: la base falló entre el pago y el cambio de estado. Se deshizo todo: ni pago ni PAGADA
                log("No se pudo registrar el cobro de la atención " + idAtencion, e);
                request.setAttribute("errores", Map.of("general",
                        "No se pudo registrar el cobro por un problema con la base de datos. No se cobró nada; vuelve a intentarlo."));
                formulario(request, response, f, idAtencion);
            }
        } catch (AccesoDenegadoException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (PagoYaRegistradoException e) {
            error(request, e.getMessage());
            ir(request, response, "/atenciones?accion=ver&id=" + e.getIdAtencion());
        } catch (NegocioException e) {
            // Por ejemplo, el total cambió: se vuelve a abrir el cobro con el total nuevo
            error(request, e.getMessage());
            ir(request, response, "/pagos?accion=cobrar&atencion=" + f.get("atencion"));
        }
    }

    private void pendientes(HttpServletRequest request, HttpServletResponse response, UsuarioSesion usuario)
            throws ServletException, IOException {
        int pagina;
        try {
            pagina = Integer.parseInt(request.getParameter("pagina"));
        } catch (NumberFormatException e) {
            pagina = 1;
        }
        request.setAttribute("pagina", atenciones.listar("pendientes", pagina, usuario));
        request.setAttribute("puedeCobrar", negocio.puedeCobrar(usuario));
        mostrar(request, response, "pago/pendientes.jsp");
    }

    /** Resumen de la atención (sin datos clínicos), total y medio de pago. */
    private void formulario(HttpServletRequest request, HttpServletResponse response, Formulario f, int idAtencion)
            throws ServletException, IOException {
        request.setAttribute("a", negocio.paraCobrar(idAtencion, usuario(request)));
        request.setAttribute("f", f);
        request.setAttribute("metodos", MetodoPago.values());
        mostrar(request, response, "pago/form.jsp");
    }
}
