package pe.odontocita.controlador;

import jakarta.persistence.PersistenceException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import pe.odontocita.modelo.Atencion;
import pe.odontocita.modelo.Cita;
import pe.odontocita.modelo.DetallePlan;
import pe.odontocita.modelo.PlanTratamiento;
import pe.odontocita.modelo.Tratamiento;
import pe.odontocita.negocio.AccesoDenegadoException;
import pe.odontocita.negocio.AtencionNegocio;
import pe.odontocita.negocio.AtencionYaRegistradaException;
import pe.odontocita.negocio.FormularioAtencion;
import pe.odontocita.negocio.NegocioException;
import pe.odontocita.negocio.PagoNegocio;
import pe.odontocita.negocio.ValidacionException;
import pe.odontocita.seguridad.UsuarioSesion;

/**
 * RF11: atenciones (maestro-detalle).
 *   GET  listar (por defecto) · registrar (?cita=) · corregir (?id=) · ver (?id= o ?cita=)
 *   POST guardar (nueva o corregida)
 */
@WebServlet("/atenciones")
public class AtencionServlet extends ServletBase {

    private final AtencionNegocio negocio = new AtencionNegocio();
    private final PagoNegocio pagos = new PagoNegocio();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UsuarioSesion usuario = usuario(request);
        try {
            switch (accion(request, "listar")) {
                case "registrar":
                    int idCita = entero(request, "cita");
                    formulario(request, response, FormularioAtencion.nueva(idCita, valor(request, "plan")),
                            negocio.citaParaAtender(idCita, usuario), null);
                    break;
                case "corregir":
                    Atencion aCorregir = negocio.obtener(entero(request, "id"), usuario);
                    if (!usuario.isOdontologo()) {
                        throw new AccesoDenegadoException();
                    }
                    if (!negocio.puedeCorregir(aCorregir, usuario)) {
                        throw new NegocioException("La atención ya fue cobrada: no se puede corregir.");
                    }
                    formulario(request, response, FormularioAtencion.de(aCorregir), aCorregir.getCita(), aCorregir);
                    break;
                case "ver":
                    int id = request.getParameter("cita") != null
                            ? negocio.idDeCita(entero(request, "cita"), usuario)
                            : entero(request, "id");
                    ver(request, response, negocio.obtener(id, usuario), usuario);
                    break;
                default:
                    listar(request, response, usuario);
            }
        } catch (AccesoDenegadoException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (AtencionYaRegistradaException e) {
            error(request, e.getMessage());
            ir(request, response, "/atenciones?accion=ver&id=" + e.getIdAtencion());
        } catch (NegocioException e) {
            error(request, e.getMessage());
            ir(request, response, usuario.isOdontologo() ? "/citas" : "/atenciones");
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
        FormularioAtencion f = FormularioAtencion.desde(request.getParameterMap());
        try {
            try {
                if (f.isNueva()) {
                    int id = negocio.registrar(f, usuario);
                    exito(request, "Atención registrada. La cita quedó como atendida.");
                    ir(request, response, "/atenciones?accion=ver&id=" + id);
                } else {
                    int id = Integer.parseInt(f.getId());
                    negocio.corregir(id, f, usuario);
                    exito(request, "Atención corregida.");
                    ir(request, response, "/atenciones?accion=ver&id=" + id);
                }
            } catch (ValidacionException e) {
                // Se vuelve al formulario con las filas tal como estaban y el mensaje de error
                volverAlFormulario(request, response, f, e.getErrores());
            } catch (PersistenceException e) {
                // T03: la base falló a la mitad. La transacción ya se deshizo: no quedó nada a medias
                log("No se pudo guardar la atención de la cita " + f.getCita(), e);
                // "general": no es un dato mal escrito, así que no se marca ningún campo en rojo
                volverAlFormulario(request, response, f, Map.of("general",
                        "No se pudo guardar por un problema con la base de datos. No se guardó nada; vuelve a intentarlo."));
            }
        } catch (AccesoDenegadoException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (AtencionYaRegistradaException e) {
            error(request, e.getMessage());
            ir(request, response, "/atenciones?accion=ver&id=" + e.getIdAtencion());
        } catch (NegocioException e) {
            error(request, e.getMessage());
            ir(request, response, f.isNueva() ? "/citas" : "/atenciones?accion=ver&id=" + f.getId());
        }
    }

    private void listar(HttpServletRequest request, HttpServletResponse response, UsuarioSesion usuario)
            throws ServletException, IOException {
        String estado = request.getParameter("estado");
        if (!"pendientes".equals(estado) && !"pagadas".equals(estado)) {
            estado = "todas";
        }
        request.setAttribute("estado", estado);
        request.setAttribute("pagina", negocio.listar(estado, numeroDePagina(request), usuario));
        mostrar(request, response, "atencion/lista.jsp");
    }

    private void ver(HttpServletRequest request, HttpServletResponse response, Atencion atencion, UsuarioSesion usuario)
            throws ServletException, IOException {
        request.setAttribute("a", atencion);
        request.setAttribute("verClinico", negocio.puedeVerClinico(usuario));
        request.setAttribute("puedeCorregir", negocio.puedeCorregir(atencion, usuario));
        // Lo del cobro solo lo ven admin y recepción (el odontólogo no entra a /pagos)
        request.setAttribute("puedeCobrar", atencion.isPendiente() && pagos.puedeCobrar(usuario));
        request.setAttribute("pago", atencion.isPendiente() ? null : pagos.deAtencion(atencion.getId(), usuario));
        mostrar(request, response, "atencion/ver.jsp");
    }

    /** El mismo formulario con lo que se escribió y los errores. */
    private void volverAlFormulario(HttpServletRequest request, HttpServletResponse response, FormularioAtencion f,
                                    Map<String, String> errores) throws ServletException, IOException {
        UsuarioSesion usuario = usuario(request);
        request.setAttribute("errores", errores);
        if (f.isNueva()) {
            formulario(request, response, f, negocio.citaParaAtender(Integer.parseInt(f.getCita()), usuario), null);
        } else {
            Atencion original = negocio.obtener(Integer.parseInt(f.getId()), usuario);
            formulario(request, response, f, original.getCita(), original);
        }
    }

    /** Formulario maestro-detalle: cabecera con los datos de la cita y una fila por tratamiento. */
    private void formulario(HttpServletRequest request, HttpServletResponse response, FormularioAtencion f,
                            Cita cita, Atencion atencion) throws ServletException, IOException {
        PlanTratamiento plan = f.getPlan().isEmpty() ? null : negocio.planParaFormulario(Integer.parseInt(f.getPlan()), cita);
        List<Tratamiento> tratamientos;
        Map<Integer, BigDecimal> guardados;
        if (plan == null) {
            tratamientos = negocio.tratamientosPara(atencion);
            guardados = AtencionNegocio.preciosGuardados(atencion);
            if (atencion == null) {
                // Si el paciente tiene un plan con este odontólogo, se ofrece atender dentro del plan
                request.setAttribute("planes", negocio.planesParaAtender(cita));
            }
        } else {
            // Dentro del plan solo se eligen sus tratamientos, con el precio del plan y lo que queda por hacer
            tratamientos = new ArrayList<>();
            for (DetallePlan d : plan.getDetalles()) {
                tratamientos.add(d.getTratamiento());
            }
            guardados = plan.getPrecios();
            Map<String, Integer> quedan = new HashMap<>();
            negocio.restanteDelPlan(plan, atencion).forEach((id, n) -> quedan.put(id.toString(), n));
            request.setAttribute("quedan", quedan);
        }
        request.setAttribute("plan", plan);
        // Precio por tratamiento (clave de texto, como llegan las filas): el guardado si ya estaba (RN06), si no el de hoy
        Map<String, BigDecimal> precios = new HashMap<>();
        for (Tratamiento t : tratamientos) {
            precios.put(t.getId().toString(), guardados.getOrDefault(t.getId(), t.getPrecio()));
        }
        request.setAttribute("f", f);
        // Una atención nueva empieza con una fila vacía
        request.setAttribute("filas", f.getFilas().isEmpty() ? List.of(new FormularioAtencion.Fila("", "1")) : f.getFilas());
        request.setAttribute("cita", cita);
        request.setAttribute("atencion", atencion);
        request.setAttribute("tratamientos", tratamientos);
        request.setAttribute("precios", precios);
        mostrar(request, response, "atencion/form.jsp");
    }
}
