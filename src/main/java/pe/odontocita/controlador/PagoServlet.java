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
import pe.odontocita.negocio.PlanNegocio;
import pe.odontocita.negocio.ReglasPlan;
import pe.odontocita.negocio.ValidacionException;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Reloj;

/**
 * RF12–RF13: cobros. Solo entran admin y recepción (FiltroAcceso).
 *   GET  pendientes (por defecto) · cobrar (?atencion=) · constancia (?atencion=, PDF)
 *   GET  cuotas (?atencion=, pasar la atención a un plan de cuotas)
 *   POST guardar (registra el cobro) · cuotas (crea el plan de cuotas)
 */
@WebServlet("/pagos")
public class PagoServlet extends ServletBase {

    private final PagoNegocio negocio = new PagoNegocio();
    private final AtencionNegocio atenciones = new AtencionNegocio();
    private final PlanNegocio planes = new PlanNegocio();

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
                case "cuotas":
                    Formulario fc = new Formulario().poner("cuotas", "3").poner("primeraCuota", Reloj.hoy().toString());
                    formularioCuotas(request, response, fc, entero(request, "atencion"));
                    break;
                case "constancia":
                    int idAtencion = entero(request, "atencion");
                    enviarPdf(response, "constancia-atencion-" + idAtencion, negocio.constancia(idAtencion, usuario));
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
        if ("cuotas".equals(accion(request, ""))) {
            pasarACuotas(request, response, usuario);
            return;
        }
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
        request.setAttribute("pagina", atenciones.listar("pendientes", numeroDePagina(request), usuario));
        request.setAttribute("puedeCobrar", negocio.puedeCobrar(usuario));
        mostrar(request, response, "pago/pendientes.jsp");
    }

    /** RN18: la atención por cobrar se pasa a un plan de cuotas; después se cobran desde Planes. */
    private void pasarACuotas(HttpServletRequest request, HttpServletResponse response, UsuarioSesion usuario)
            throws ServletException, IOException {
        Formulario f = Formulario.desde(request.getParameterMap());
        try {
            int idAtencion = Integer.parseInt(f.get("atencion"));
            try {
                int idPlan = planes.pasarACuotas(f, usuario);
                exito(request, "La atención pasó a un plan de " + f.get("cuotas") + " cuotas. Ya puedes cobrar la primera.");
                ir(request, response, "/planes?accion=ver&id=" + idPlan);
            } catch (ValidacionException e) {
                request.setAttribute("errores", e.getErrores());
                formularioCuotas(request, response, f, idAtencion);
            } catch (PersistenceException e) {
                log("No se pudo pasar a cuotas la atención " + idAtencion, e);
                request.setAttribute("errores", Map.of("general",
                        "No se pudo guardar por un problema con la base de datos. No se cambió nada; vuelve a intentarlo."));
                formularioCuotas(request, response, f, idAtencion);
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
            ir(request, response, "/atenciones?accion=ver&id=" + f.get("atencion"));
        }
    }

    /** Resumen de la atención y el formulario de las cuotas (número y primer vencimiento). */
    private void formularioCuotas(HttpServletRequest request, HttpServletResponse response, Formulario f, int idAtencion)
            throws ServletException, IOException {
        request.setAttribute("a", negocio.paraCobrar(idAtencion, usuario(request)));
        request.setAttribute("f", f);
        request.setAttribute("maxCuotas", ReglasPlan.MAX_CUOTAS);
        request.setAttribute("minCuotas", ReglasPlan.MIN_CUOTAS_DESDE_ATENCION);
        request.setAttribute("hoy", Reloj.hoy().toString());
        request.setAttribute("ultimoDia", Reloj.hoy().plusDays(ReglasPlan.DIAS_MAX_PRIMERA_CUOTA).toString());
        mostrar(request, response, "pago/cuotas.jsp");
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
