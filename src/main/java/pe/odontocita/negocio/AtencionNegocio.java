package pe.odontocita.negocio;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import pe.odontocita.dao.AtencionDAO;
import pe.odontocita.dao.CitaDAO;
import pe.odontocita.dao.PlanDAO;
import pe.odontocita.dao.TratamientoDAO;
import pe.odontocita.modelo.Atencion;
import pe.odontocita.modelo.Cita;
import pe.odontocita.modelo.DetalleAtencion;
import pe.odontocita.modelo.EstadoCita;
import pe.odontocita.modelo.EstadoPago;
import pe.odontocita.modelo.PlanTratamiento;
import pe.odontocita.modelo.Tratamiento;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Pagina;
import pe.odontocita.util.Reloj;
import pe.odontocita.util.Transaccion;

/**
 * RF11: atención de una cita (maestro-detalle).
 * Permisos (sección 4 del diseño): el odontólogo registra y corrige solo las atenciones de sus citas (RN10);
 * admin y recepción las consultan sin los datos clínicos (observaciones y alergias).
 */
public class AtencionNegocio {

    public static final int POR_PAGINA = 10;

    /** La cita que se va a atender, para la cabecera del formulario. */
    public Cita citaParaAtender(int idCita, UsuarioSesion usuario) {
        exigirOdontologo(usuario);
        LocalDateTime ahora = Reloj.ahora();
        return Transaccion.resultado(em -> {
            Cita cita = new CitaDAO(em).buscarPorId(idCita);
            if (cita == null) {
                throw new NegocioException("La cita no existe.");
            }
            revisarQueSePuedeAtender(em, cita, usuario, ahora);
            return cita;
        });
    }

    /**
     * T1: registra la atención con sus detalles y deja la cita ATENDIDA, todo en una transacción.
     * Si algo falla a la mitad (por ejemplo, el segundo detalle), no queda nada guardado (prueba T03).
     */
    public int registrar(FormularioAtencion f, UsuarioSesion usuario) {
        exigirOdontologo(usuario);
        Map<String, String> errores = ReglasAtencion.validar(f);
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
        int idCita = Integer.parseInt(f.getCita());
        Integer idPlan = f.getPlan().isEmpty() ? null : Integer.valueOf(f.getPlan());
        Map<Integer, Integer> cantidades = ReglasAtencion.cantidades(f);
        LocalDateTime ahora = Reloj.ahora();
        try {
            return Transaccion.resultado(em -> {
                // Mismo orden que la agenda: odontólogo, paciente y cita. Así no se cruza con una
                // inasistencia o una cancelación que recepción haga al mismo tiempo.
                Cita cita = new CitaDAO(em).bloquearConOdontologoYPaciente(idCita);
                if (cita == null) {
                    throw new NegocioException("La cita no existe.");
                }
                revisarQueSePuedeAtender(em, cita, usuario, ahora);

                Atencion atencion = new Atencion();
                atencion.setCita(cita);
                atencion.setObservaciones(textoOpcional(f.getObservaciones()));
                if (idPlan == null) {
                    ReglasAtencion.aplicar(atencion, cantidades, new TratamientoDAO(em).porIds(cantidades.keySet()));
                } else {
                    // Dentro de un plan: el plan se bloquea al final (después de la cita), como en todo el sistema
                    PlanTratamiento plan = planDeLaCita(em, new PlanDAO(em).bloquear(idPlan), cita);
                    revisarContraElPlan(em, plan, cantidades, null);
                    ReglasAtencion.aplicar(atencion, cantidades, new TratamientoDAO(em).porIds(cantidades.keySet()), plan.getPrecios());
                    atencion.cubrirCon(plan);  // no se cobra aparte: la paga el plan
                }
                new AtencionDAO(em).registrar(atencion);  // los detalles se guardan con ella (cascade)
                cita.setEstado(EstadoCita.ATENDIDA);
                return atencion.getId();
            });
        } catch (PersistenceException e) {
            // Respaldo del UNIQUE de la base: una cita, una atención (RN05)
            if (Transaccion.violaRestriccion(e, "uq_atencion_cita")) {
                throw new NegocioException("Esta cita ya tiene su atención registrada; no se creó otra.");
            }
            throw e;
        }
    }

    /** T5: corregir una atención todavía no cobrada: observaciones, tratamientos y cantidades. */
    public void corregir(int id, FormularioAtencion f, UsuarioSesion usuario) {
        exigirOdontologo(usuario);
        Map<String, String> errores = ReglasAtencion.validar(f);
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
        Map<Integer, Integer> cantidades = ReglasAtencion.cantidades(f);
        Transaccion.ejecutar(em -> {
            AtencionDAO dao = new AtencionDAO(em);
            Atencion atencion = dao.bloquear(id);
            if (atencion == null) {
                throw new NegocioException("La atención no existe.");
            }
            exigirSuya(atencion.getCita(), usuario);
            if (!atencion.isCorregible()) {
                throw new NegocioException("La atención ya fue cobrada: no se puede corregir (RN09).");
            }
            // @Version: si cambió desde que se abrió el formulario, no se pisa lo que hizo el otro
            if (!String.valueOf(atencion.getVersion()).equals(f.getVersion())) {
                throw new NegocioException("La atención cambió desde que abriste el formulario. Revisa los datos y vuelve a corregir.");
            }
            atencion.setObservaciones(textoOpcional(f.getObservaciones()));
            if (atencion.getPlan() == null) {
                ReglasAtencion.aplicar(atencion, cantidades, new TratamientoDAO(em).porIds(cantidades.keySet()));
            } else {
                // Sigue en el mismo plan: se revisa contra lo presupuestado sin contar lo que ella misma tenía
                PlanTratamiento plan = new PlanDAO(em).bloquear(atencion.getPlan().getId());
                revisarContraElPlan(em, plan, cantidades, atencion.getId());
                ReglasAtencion.aplicar(atencion, cantidades, new TratamientoDAO(em).porIds(cantidades.keySet()), plan.getPrecios());
            }
            dao.subirVersion(atencion);
        });
    }

    public Atencion obtener(int id, UsuarioSesion usuario) {
        Atencion atencion = Transaccion.resultado(em -> new AtencionDAO(em).buscarPorId(id));
        if (atencion == null) {
            throw new NegocioException("La atención no existe.");
        }
        if (usuario.isOdontologo()) {
            exigirSuya(atencion.getCita(), usuario);
        }
        return atencion;
    }

    /** El id de la atención de una cita (para ir a verla desde la agenda). */
    public int idDeCita(int idCita, UsuarioSesion usuario) {
        Integer id = Transaccion.resultado(em -> new AtencionDAO(em).idPorCita(idCita));
        if (id == null) {
            throw new NegocioException("Esa cita no tiene una atención registrada.");
        }
        obtener(id, usuario);  // revisa que el odontólogo pueda verla
        return id;
    }

    /** Lista paginada: el odontólogo ve solo las suyas. estado: "pendientes", "pagadas" o cualquier otro = todas. */
    public Pagina<Atencion> listar(String estado, int numero, UsuarioSesion usuario) {
        EstadoPago filtro = "pendientes".equals(estado) ? EstadoPago.PENDIENTE
                : "pagadas".equals(estado) ? EstadoPago.PAGADA : null;
        Integer idOdontologo = usuario.isOdontologo() ? usuario.getIdOdontologo() : null;
        return Transaccion.resultado(em -> {
            AtencionDAO dao = new AtencionDAO(em);
            long total = dao.contar(idOdontologo, filtro);
            int pagina = Pagina.corregir(numero, POR_PAGINA, total);
            return new Pagina<>(dao.listar(idOdontologo, filtro, Pagina.inicio(pagina, POR_PAGINA), POR_PAGINA),
                    pagina, POR_PAGINA, total);
        });
    }

    /**
     * Tratamientos para elegir: los activos y, al corregir, también los que ya tiene la atención
     * (aunque luego se hayan desactivado, para poder dejarlos).
     */
    public List<Tratamiento> tratamientosPara(Atencion atencion) {
        List<Tratamiento> lista = new ArrayList<>(Transaccion.resultado(em -> new TratamientoDAO(em).listar(true)));
        if (atencion != null) {
            Set<Integer> ids = new HashSet<>();
            for (Tratamiento t : lista) {
                ids.add(t.getId());
            }
            for (DetalleAtencion d : atencion.getDetalles()) {
                if (ids.add(d.getTratamiento().getId())) {
                    lista.add(d.getTratamiento());
                }
            }
        }
        return lista;
    }

    /** Precio guardado de cada tratamiento que ya tiene la atención (RN06): al corregir se respeta ese, no el de hoy. */
    public static Map<Integer, BigDecimal> preciosGuardados(Atencion atencion) {
        Map<Integer, BigDecimal> precios = new HashMap<>();
        if (atencion != null) {
            for (DetalleAtencion d : atencion.getDetalles()) {
                precios.put(d.getTratamiento().getId(), d.getPrecioUnitario());
            }
        }
        return precios;
    }

    /** Observaciones y alergias son datos clínicos: solo los ve el odontólogo. */
    public boolean puedeVerClinico(UsuarioSesion usuario) {
        return usuario.isOdontologo();
    }

    /** ¿Puede corregirla este usuario ahora? (para mostrar el botón). */
    public boolean puedeCorregir(Atencion atencion, UsuarioSesion usuario) {
        return usuario.isOdontologo() && atencion.isCorregible()
                && atencion.getOdontologo().getId().equals(usuario.getIdOdontologo());
    }

    /** Planes (no anulados) del paciente con este odontólogo, para ofrecer «atender dentro del plan». */
    public List<PlanTratamiento> planesParaAtender(Cita cita) {
        return Transaccion.resultado(em -> {
            PlanDAO dao = new PlanDAO(em);
            List<PlanTratamiento> conAlgoPorHacer = new ArrayList<>();
            for (PlanTratamiento plan : dao.paraAtender(cita.getPaciente().getId(), cita.getOdontologo().getId())) {
                // Un plan ya hecho por completo (por ejemplo, una atención pasada a cuotas) no se ofrece
                Map<Integer, Integer> quedan = ReglasPlan.restante(plan.getPlanificado(), dao.realizado(plan.getId(), null));
                if (quedan.values().stream().anyMatch(n -> n > 0)) {
                    conAlgoPorHacer.add(plan);
                }
            }
            return conAlgoPorHacer;
        });
    }

    /** El plan completo para el formulario de la atención, revisando que sea de esta cita. */
    public PlanTratamiento planParaFormulario(int idPlan, Cita cita) {
        return Transaccion.resultado(em -> planDeLaCita(em, new PlanDAO(em).buscarPorId(idPlan), cita));
    }

    /** Tratamiento -> cuánto queda por hacer del plan (al corregir, sin contar la propia atención). */
    public Map<Integer, Integer> restanteDelPlan(PlanTratamiento plan, Atencion atencion) {
        Integer excluir = atencion == null ? null : atencion.getId();
        Map<Integer, Integer> hecho = Transaccion.resultado(em -> new PlanDAO(em).realizado(plan.getId(), excluir));
        return ReglasPlan.restante(plan.getPlanificado(), hecho);
    }

    /** El plan tiene que ser del mismo paciente y del mismo odontólogo de la cita, y no estar anulado. */
    private static PlanTratamiento planDeLaCita(EntityManager em, PlanTratamiento plan, Cita cita) {
        if (plan == null || !plan.getPaciente().getId().equals(cita.getPaciente().getId())
                || !plan.getOdontologo().getId().equals(cita.getOdontologo().getId())) {
            throw new NegocioException("Ese plan no es de este paciente contigo.");
        }
        if (plan.isAnulado()) {
            throw new NegocioException("El plan está anulado: registra la atención fuera del plan.");
        }
        return plan;
    }

    /** Solo tratamientos del plan y, con lo ya hecho, sin pasar de lo presupuestado. */
    private static void revisarContraElPlan(EntityManager em, PlanTratamiento plan, Map<Integer, Integer> cantidades,
                                            Integer excluirAtencion) {
        String problema = ReglasPlan.revisarAtencion(plan.getPlanificado(),
                new PlanDAO(em).realizado(plan.getId(), excluirAtencion), cantidades, plan.getNombres());
        if (problema != null) {
            throw new ValidacionException(Map.of("filas", problema));
        }
    }

    /** RN10 + RN04 + RN13: su cita, sin atención todavía, programada y ya empezada. */
    private static void revisarQueSePuedeAtender(EntityManager em, Cita cita, UsuarioSesion usuario, LocalDateTime ahora) {
        exigirSuya(cita, usuario);
        Integer existente = new AtencionDAO(em).idPorCita(cita.getId());
        if (existente != null) {
            throw new AtencionYaRegistradaException(existente);
        }
        if (!cita.puedeAtender(ahora)) {
            throw new NegocioException(cita.isProgramada()
                    ? "La cita empieza a las " + cita.getHoraInicio() + " del " + cita.getFechaTexto()
                            + ": la atención se registra desde esa hora."
                    : "La cita figura como «" + cita.getEstado().getTexto() + "»: no se le puede registrar una atención.");
        }
    }

    private static void exigirSuya(Cita cita, UsuarioSesion usuario) {
        if (!cita.getOdontologo().getId().equals(usuario.getIdOdontologo())) {
            throw new AccesoDenegadoException();
        }
    }

    private static void exigirOdontologo(UsuarioSesion usuario) {
        if (!usuario.isOdontologo()) {
            throw new AccesoDenegadoException();
        }
    }

    private static String textoOpcional(String texto) {
        return texto == null || texto.isBlank() ? null : texto;
    }
}
