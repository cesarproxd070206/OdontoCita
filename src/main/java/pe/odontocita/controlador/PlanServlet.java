package pe.odontocita.controlador;

import jakarta.persistence.PersistenceException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import pe.odontocita.modelo.Atencion;
import pe.odontocita.modelo.CuotaPlan;
import pe.odontocita.modelo.MetodoPago;
import pe.odontocita.modelo.PlanTratamiento;
import pe.odontocita.modelo.Tratamiento;
import pe.odontocita.negocio.AccesoDenegadoException;
import pe.odontocita.negocio.AtencionNegocio;
import pe.odontocita.negocio.Formulario;
import pe.odontocita.negocio.FormularioAtencion;
import pe.odontocita.negocio.FormularioPlan;
import pe.odontocita.negocio.NegocioException;
import pe.odontocita.negocio.PlanNegocio;
import pe.odontocita.negocio.ReglasPlan;
import pe.odontocita.negocio.ValidacionException;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Reloj;

/**
 * RF16: planes de tratamiento con pago en cuotas.
 *   GET  listar (por defecto) · nuevo (?paciente=) · ver (?id=) · cobrar (?id=)
 *   POST guardar (crea el plan) · cobrar (la siguiente cuota) · anular
 */
@WebServlet("/planes")
public class PlanServlet extends ServletBase {

    private static final String RUTA = "/planes";

    private final PlanNegocio negocio = new PlanNegocio();
    private final AtencionNegocio atenciones = new AtencionNegocio();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UsuarioSesion usuario = usuario(request);
        try {
            switch (accion(request, "listar")) {
                case "nuevo":
                    formulario(request, response, FormularioPlan.nuevo(entero(request, "paciente"), Reloj.hoy()));
                    break;
                case "ver":
                    ver(request, response, entero(request, "id"), usuario);
                    break;
                case "cobrar":
                    Formulario f = new Formulario().poner("metodo", MetodoPago.EFECTIVO.name());
                    cobro(request, response, f, entero(request, "id"));
                    break;
                case "constancia":
                    int idPlan = entero(request, "id");
                    int numero = entero(request, "cuota");
                    // El nombre del archivo se arma solo con números (nunca con lo que escribió el usuario)
                    enviarPdf(response, "constancia-plan-" + idPlan + "-cuota-" + numero, negocio.constancia(idPlan, numero, usuario));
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
            String id = request.getParameter("id");
            boolean delPlan = ("cobrar".equals(accion(request, "")) || "constancia".equals(accion(request, ""))) && id != null;
            ir(request, response, delPlan ? RUTA + "?accion=ver&id=" + entero(request, "id") : RUTA);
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
                case "cobrar":
                    cobrar(request, response, usuario);
                    break;
                case "anular":
                    int id = entero(request, "id");
                    try {
                        negocio.anular(id, valor(request, "motivo"), usuario);
                        exito(request, "Plan anulado.");
                    } catch (ValidacionException e) {
                        error(request, e.getErrores().get("motivo"));
                    }
                    ir(request, response, RUTA + "?accion=ver&id=" + id);
                    break;
                default:
                    response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            }
        } catch (AccesoDenegadoException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (NegocioException e) {
            error(request, e.getMessage());
            String id = request.getParameter("id") != null ? request.getParameter("id") : request.getParameter("plan");
            ir(request, response, id != null && id.matches("\\d{1,9}") ? RUTA + "?accion=ver&id=" + id : RUTA);
        }
    }

    private void guardar(HttpServletRequest request, HttpServletResponse response, UsuarioSesion usuario)
            throws ServletException, IOException {
        FormularioPlan f = FormularioPlan.desde(request.getParameterMap());
        try {
            int id = negocio.crear(f, usuario);
            exito(request, "Plan creado. Recepción ya puede cobrar sus cuotas.");
            ir(request, response, RUTA + "?accion=ver&id=" + id);
        } catch (ValidacionException e) {
            request.setAttribute("errores", e.getErrores());
            formulario(request, response, f);
        } catch (PersistenceException e) {
            log("No se pudo guardar el plan del paciente " + f.getPaciente(), e);
            request.setAttribute("errores", Map.of("general",
                    "No se pudo guardar por un problema con la base de datos. No se guardó nada; vuelve a intentarlo."));
            formulario(request, response, f);
        }
    }

    private void cobrar(HttpServletRequest request, HttpServletResponse response, UsuarioSesion usuario)
            throws ServletException, IOException {
        Formulario f = Formulario.desde(request.getParameterMap());
        int idPlan = Integer.parseInt(f.get("plan"));
        try {
            CuotaPlan cuota = negocio.cobrarCuota(f, usuario);
            PlanTratamiento plan = cuota.getPlan();
            exito(request, "Cuota " + cuota.getNumero() + " de " + plan.getNumeroCuotas() + " cobrada: S/ " + cuota.getMonto()
                    + " en " + cuota.getMetodo().getTexto().toLowerCase() + "."
                    + (plan.isVigente() ? "" : " El plan quedó pagado.")
                    + " Ya puedes descargar la constancia en el cronograma.");
            ir(request, response, RUTA + "?accion=ver&id=" + idPlan);
        } catch (ValidacionException e) {
            request.setAttribute("errores", e.getErrores());
            cobro(request, response, f, idPlan);
        } catch (PersistenceException e) {
            log("No se pudo cobrar la cuota del plan " + idPlan, e);
            request.setAttribute("errores", Map.of("general",
                    "No se pudo registrar el cobro por un problema con la base de datos. No se cobró nada; vuelve a intentarlo."));
            cobro(request, response, f, idPlan);
        }
    }

    private void listar(HttpServletRequest request, HttpServletResponse response, UsuarioSesion usuario)
            throws ServletException, IOException {
        String estado = request.getParameter("estado");
        if (!"vigentes".equals(estado) && !"pagados".equals(estado) && !"anulados".equals(estado) && !"todos".equals(estado)) {
            estado = "vigentes";
        }
        request.setAttribute("estado", estado);
        request.setAttribute("pagina", negocio.listar(estado, numeroDePagina(request), usuario));
        request.setAttribute("hoy", Reloj.hoy());
        mostrar(request, response, "plan/lista.jsp");
    }

    private void ver(HttpServletRequest request, HttpServletResponse response, int id, UsuarioSesion usuario)
            throws ServletException, IOException {
        PlanTratamiento plan = negocio.obtener(id, usuario);
        List<Atencion> hechas = negocio.atenciones(id);
        request.setAttribute("p", plan);
        request.setAttribute("atenciones", hechas);
        request.setAttribute("realizado", negocio.realizado(id));
        request.setAttribute("hoy", Reloj.hoy());
        request.setAttribute("verClinico", negocio.puedeVerClinico(usuario));
        request.setAttribute("puedeCobrar", plan.isVigente() && negocio.puedeCobrar(usuario));
        request.setAttribute("verCobros", negocio.puedeVerCobros(usuario));
        request.setAttribute("puedeAnular", negocio.puedeAnular(plan, hechas, usuario));
        mostrar(request, response, "plan/ver.jsp");
    }

    /** Formulario maestro-detalle: paciente arriba, una fila por tratamiento y las cuotas. */
    private void formulario(HttpServletRequest request, HttpServletResponse response, FormularioPlan f)
            throws ServletException, IOException {
        request.setAttribute("paciente", negocio.pacienteParaPlan(Integer.parseInt(f.getPaciente()), usuario(request)));
        List<Tratamiento> tratamientos = atenciones.tratamientosPara(null);
        Map<String, BigDecimal> precios = new HashMap<>();
        for (Tratamiento t : tratamientos) {
            precios.put(t.getId().toString(), t.getPrecio());
        }
        request.setAttribute("f", f);
        request.setAttribute("filas", f.getFilas().isEmpty() ? List.of(new FormularioAtencion.Fila("", "1")) : f.getFilas());
        request.setAttribute("tratamientos", tratamientos);
        request.setAttribute("precios", precios);
        request.setAttribute("maxCuotas", ReglasPlan.MAX_CUOTAS);
        request.setAttribute("hoy", Reloj.hoy().toString());
        request.setAttribute("ultimoDia", Reloj.hoy().plusDays(ReglasPlan.DIAS_MAX_PRIMERA_CUOTA).toString());
        mostrar(request, response, "plan/form.jsp");
    }

    /** La siguiente cuota del plan con el medio de pago (como el cobro de una atención). */
    private void cobro(HttpServletRequest request, HttpServletResponse response, Formulario f, int idPlan)
            throws ServletException, IOException {
        PlanTratamiento plan = negocio.paraCobrar(idPlan, usuario(request));
        request.setAttribute("p", plan);
        request.setAttribute("cuota", plan.getSiguienteCuota());
        request.setAttribute("hoy", Reloj.hoy());
        request.setAttribute("f", f);
        request.setAttribute("metodos", MetodoPago.values());
        mostrar(request, response, "plan/cobrar.jsp");
    }
}
