package pe.odontocita.negocio;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import pe.odontocita.dao.AtencionDAO;
import pe.odontocita.dao.PacienteDAO;
import pe.odontocita.dao.PlanDAO;
import pe.odontocita.dao.TratamientoDAO;
import pe.odontocita.modelo.Atencion;
import pe.odontocita.modelo.CuotaPlan;
import pe.odontocita.modelo.EstadoPlan;
import pe.odontocita.modelo.MetodoPago;
import pe.odontocita.modelo.Odontologo;
import pe.odontocita.modelo.Paciente;
import pe.odontocita.modelo.PlanTratamiento;
import pe.odontocita.modelo.Usuario;
import pe.odontocita.reporte.ConstanciaCuotaPdf;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Pagina;
import pe.odontocita.util.Reloj;
import pe.odontocita.util.Transaccion;

/**
 * RF16: planes de tratamiento con pago en cuotas.
 * Permisos: el odontólogo arma y anula sus planes (y ve solo los suyos); recepción cobra las cuotas;
 * el administrador consulta y también puede anular. El diagnóstico es clínico: solo lo ve el odontólogo.
 */
public class PlanNegocio {

    public static final int POR_PAGINA = 10;

    /** estado: "vigentes", "pagados", "anulados" o cualquier otro = todos. */
    public Pagina<PlanTratamiento> listar(String estado, int numero, UsuarioSesion usuario) {
        EstadoPlan filtro = switch (estado) {
            case "vigentes" -> EstadoPlan.VIGENTE;
            case "pagados" -> EstadoPlan.PAGADO;
            case "anulados" -> EstadoPlan.ANULADO;
            default -> null;
        };
        Integer idOdontologo = usuario.isOdontologo() ? usuario.getIdOdontologo() : null;
        return Transaccion.resultado(em -> {
            PlanDAO dao = new PlanDAO(em);
            long total = dao.contar(idOdontologo, filtro);
            int pagina = Pagina.corregir(numero, POR_PAGINA, total);
            return new Pagina<>(dao.listar(idOdontologo, filtro, Pagina.inicio(pagina, POR_PAGINA), POR_PAGINA),
                    pagina, POR_PAGINA, total);
        });
    }

    /** El plan completo. El odontólogo solo ve los suyos (RN10). */
    public PlanTratamiento obtener(int id, UsuarioSesion usuario) {
        PlanTratamiento plan = Transaccion.resultado(em -> new PlanDAO(em).buscarPorId(id));
        if (plan == null) {
            throw new NegocioException("El plan no existe.");
        }
        if (usuario.isOdontologo() && !esSuyo(plan, usuario)) {
            throw new AccesoDenegadoException();
        }
        return plan;
    }

    /** Atenciones hechas dentro del plan (llamar después de obtener, que ya revisó el permiso). */
    public List<Atencion> atenciones(int idPlan) {
        return Transaccion.resultado(em -> new PlanDAO(em).atenciones(idPlan));
    }

    /** Tratamiento -> cantidad ya hecha (para mostrar el avance). */
    public Map<Integer, Integer> realizado(int idPlan) {
        return Transaccion.resultado(em -> new PlanDAO(em).realizado(idPlan, null));
    }

    /** Planes del paciente para su ficha. El odontólogo ve solo los suyos. */
    public List<PlanTratamiento> dePaciente(int idPaciente, UsuarioSesion usuario) {
        Integer idOdontologo = usuario.isOdontologo() ? usuario.getIdOdontologo() : null;
        return Transaccion.resultado(em -> new PlanDAO(em).dePaciente(idPaciente, idOdontologo));
    }

    /** El paciente para el que el odontólogo arma un plan: activo y con alguna cita con él. */
    public Paciente pacienteParaPlan(int idPaciente, UsuarioSesion usuario) {
        exigirOdontologo(usuario);
        return Transaccion.resultado(em -> revisarPaciente(em, new PacienteDAO(em).buscarPorId(idPaciente), usuario));
    }

    /**
     * T: crea el plan con sus tratamientos y sus cuotas, todo en una transacción.
     * Los precios son los de hoy (RN06) y el total y las cuotas los calcula el servidor.
     */
    public int crear(FormularioPlan f, UsuarioSesion usuario) {
        exigirOdontologo(usuario);
        Map<String, String> errores = ReglasPlan.validar(f, Reloj.hoy());
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
        int idPaciente = Integer.parseInt(f.getPaciente());
        int numero = ReglasPlan.numeroCuotas(f.getCuotas());
        LocalDate primera = ReglasPlan.fecha(f.getPrimeraCuota());
        Map<Integer, Integer> cantidades = ReglasAtencion.cantidades(f.getFilas());
        return Transaccion.resultado(em -> {
            // Bloquea al paciente: si recepción lo desactiva a la vez, uno espera al otro
            Paciente paciente = revisarPaciente(em, new PacienteDAO(em).bloquear(idPaciente), usuario);
            PlanTratamiento plan = new PlanTratamiento();
            plan.setPaciente(paciente);
            plan.setOdontologo(em.getReference(Odontologo.class, usuario.getIdOdontologo()));
            plan.setDiagnostico(f.getDiagnostico().isBlank() ? null : f.getDiagnostico());
            plan.setNumeroCuotas(numero);
            ReglasPlan.aplicar(plan, cantidades, new TratamientoDAO(em).porIds(cantidades.keySet()));
            for (CuotaPlan cuota : ReglasPlan.cuotas(plan.getTotal(), numero, primera)) {
                plan.agregarCuota(cuota);
            }
            new PlanDAO(em).registrar(plan);  // el plan, sus tratamientos y sus cuotas, juntos
            return plan.getId();
        });
    }

    /**
     * RN18: recepción pasa a cuotas una atención por cobrar. Crea el plan con los mismos tratamientos y precios y deja la
     * atención CUBIERTA, todo en una transacción. Bloquea la atención, igual que el cobro y la corrección: si alguien la
     * cobra o la corrige a la vez, uno espera al otro y no queda cobrada y en cuotas al mismo tiempo.
     */
    public int pasarACuotas(Formulario f, UsuarioSesion usuario) {
        exigirRecepcion(usuario);
        Map<String, String> errores = new LinkedHashMap<>();
        ReglasPlan.validarCuotas(f.get("cuotas"), f.get("primeraCuota"), Reloj.hoy(), ReglasPlan.MIN_CUOTAS_DESDE_ATENCION, errores);
        if (ReglasCobro.monto(f.get("monto")) == null) {
            errores.put("general", "Falta el monto de la atención. Vuelve a abrir el cobro desde la lista.");
        }
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
        int idAtencion = Integer.parseInt(f.get("atencion"));
        int numero = ReglasPlan.numeroCuotas(f.get("cuotas"));
        LocalDate primera = ReglasPlan.fecha(f.get("primeraCuota"));
        BigDecimal montoVisto = ReglasCobro.monto(f.get("monto"));
        return Transaccion.resultado(em -> {
            Atencion atencion = new AtencionDAO(em).bloquear(idAtencion);
            if (atencion == null) {
                throw new NegocioException("La atención no existe.");
            }
            if (atencion.isCubierta()) {
                throw new NegocioException("Esta atención ya está en un plan de cuotas.");
            }
            if (!atencion.isPendiente()) {
                throw new PagoYaRegistradoException(idAtencion);
            }
            if (!ReglasCobro.montoEsElTotal(montoVisto, atencion.getTotal())) {
                throw new NegocioException("El total de la atención cambió mientras abrías el cobro (ahora es S/ "
                        + atencion.getTotal() + "). Revisa el detalle y vuelve a intentarlo.");
            }
            PlanTratamiento plan = ReglasPlan.desdeAtencion(atencion, numero, primera);
            new PlanDAO(em).registrar(plan);
            atencion.cubrirCon(plan);
            return plan.getId();
        });
    }

    /** El plan cuya siguiente cuota se va a cobrar. */
    public PlanTratamiento paraCobrar(int idPlan, UsuarioSesion usuario) {
        exigirRecepcion(usuario);
        PlanTratamiento plan = obtener(idPlan, usuario);
        if (!plan.isVigente()) {
            throw new NegocioException("El plan está " + plan.getEstado().getTexto().toLowerCase() + ": no tiene cuotas por cobrar.");
        }
        return plan;
    }

    /**
     * T: cobra la siguiente cuota y, si era la última, deja el plan PAGADO, todo en una transacción.
     * Las cuotas se cobran en orden. Si otra persona cobró esa misma cuota hace un momento, no se cobra dos veces.
     */
    public CuotaPlan cobrarCuota(Formulario f, UsuarioSesion usuario) {
        exigirRecepcion(usuario);
        Map<String, String> errores = ReglasCobro.validar(f);
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
        int idPlan = Integer.parseInt(f.get("plan"));
        int numero = Integer.parseInt(f.get("cuota"));
        MetodoPago metodo = ReglasCobro.metodo(f.get("metodo"));
        String referencia = ReglasCobro.referencia(metodo, f.get("referencia"));
        BigDecimal montoVisto = ReglasCobro.monto(f.get("monto"));
        LocalDateTime ahora = Reloj.ahora();
        return Transaccion.resultado(em -> {
            PlanTratamiento plan = new PlanDAO(em).bloquear(idPlan);
            if (plan == null) {
                throw new NegocioException("El plan no existe.");
            }
            if (!plan.isVigente()) {
                throw new NegocioException("El plan está " + plan.getEstado().getTexto().toLowerCase() + ": no tiene cuotas por cobrar.");
            }
            CuotaPlan cuota = plan.getSiguienteCuota();
            if (cuota == null || cuota.getNumero() != numero) {
                throw new NegocioException("La cuota " + numero + " ya se cobró. Revisa el cronograma antes de cobrar otra.");
            }
            if (!ReglasCobro.montoEsElTotal(montoVisto, cuota.getMonto())) {
                throw new NegocioException("El monto de la cuota no coincide con el que se mostró. Vuelve a abrir el cobro.");
            }
            cuota.pagar(metodo, referencia, em.getReference(Usuario.class, usuario.getIdUsuario()), ahora);
            plan.actualizarEstado();
            return cuota;
        });
    }

    /**
     * Anula un plan que todavía no tiene cuotas cobradas ni atenciones (lo hecho no se borra).
     * Lo hace su odontólogo o el administrador, con el motivo.
     */
    public void anular(int id, String motivo, UsuarioSesion usuario) {
        if (!usuario.isOdontologo() && !usuario.isAdmin()) {
            throw new AccesoDenegadoException();
        }
        String limpio = motivo == null ? "" : motivo.trim();
        if (limpio.length() < 3 || limpio.length() > 200) {
            throw new ValidacionException(Map.of("motivo", "Escribe el motivo de la anulación (de 3 a 200 caracteres)."));
        }
        LocalDateTime ahora = Reloj.ahora();
        Transaccion.ejecutar(em -> {
            PlanDAO dao = new PlanDAO(em);
            PlanTratamiento plan = dao.bloquear(id);
            if (plan == null) {
                throw new NegocioException("El plan no existe.");
            }
            if (usuario.isOdontologo() && !esSuyo(plan, usuario)) {
                throw new AccesoDenegadoException();
            }
            if (!plan.isVigente()) {
                throw new NegocioException("Solo se anula un plan vigente.");
            }
            if (plan.getCuotasPagadas() > 0) {
                throw new NegocioException("El plan ya tiene cuotas cobradas: no se puede anular.");
            }
            if (dao.tieneAtenciones(id)) {
                throw new NegocioException("El plan ya tiene atenciones registradas: no se puede anular.");
            }
            plan.anular(limpio, em.getReference(Usuario.class, usuario.getIdUsuario()), ahora);
        });
    }

    /**
     * La constancia en PDF del pago de una cuota (solo recepción y el administrador, como la de la atención).
     * Primero se leen los datos y se suelta la conexión; el PDF se arma después.
     */
    public byte[] constancia(int idPlan, int numero, UsuarioSesion usuario) {
        if (!puedeVerCobros(usuario)) {
            throw new AccesoDenegadoException();
        }
        PlanTratamiento plan = obtener(idPlan, usuario);
        for (CuotaPlan cuota : plan.getCuotas()) {
            if (cuota.getNumero() == numero) {
                if (!cuota.isPagada()) {
                    throw new NegocioException("La cuota " + numero + " todavía no se cobró: la constancia sale después del cobro.");
                }
                return ConstanciaCuotaPdf.generar(plan, cuota);
            }
        }
        throw new NegocioException("El plan no tiene una cuota " + numero + ".");
    }

    /** Medio de pago, n.º de operación y quién cobró: solo recepción y el administrador. */
    public boolean puedeVerCobros(UsuarioSesion usuario) {
        return usuario.isRecepcion() || usuario.isAdmin();
    }

    public boolean puedeCrear(UsuarioSesion usuario) {
        return usuario.isOdontologo();
    }

    public boolean puedeCobrar(UsuarioSesion usuario) {
        return usuario.isRecepcion();
    }

    /** Para mostrar el botón: la misma regla que revisa anular(). */
    public boolean puedeAnular(PlanTratamiento plan, List<Atencion> atenciones, UsuarioSesion usuario) {
        boolean quien = usuario.isAdmin() || (usuario.isOdontologo() && esSuyo(plan, usuario));
        return quien && plan.isVigente() && plan.getCuotasPagadas() == 0 && atenciones.isEmpty();
    }

    /** El diagnóstico es un dato clínico: solo lo ve el odontólogo. */
    public boolean puedeVerClinico(UsuarioSesion usuario) {
        return usuario.isOdontologo();
    }

    private static boolean esSuyo(PlanTratamiento plan, UsuarioSesion usuario) {
        return plan.getOdontologo().getId().equals(usuario.getIdOdontologo());
    }

    private static Paciente revisarPaciente(EntityManager em, Paciente paciente, UsuarioSesion usuario) {
        if (paciente == null) {
            throw new NegocioException("El paciente no existe.");
        }
        // RN10: solo pacientes que tienen alguna cita con él
        if (!new PacienteDAO(em).tieneCitaCon(paciente.getId(), usuario.getIdOdontologo())) {
            throw new AccesoDenegadoException();
        }
        if (!paciente.isActivo()) {
            throw new NegocioException("El paciente está desactivado: no se le puede armar un plan.");
        }
        return paciente;
    }

    private static void exigirOdontologo(UsuarioSesion usuario) {
        if (!usuario.isOdontologo()) {
            throw new AccesoDenegadoException();
        }
    }

    private static void exigirRecepcion(UsuarioSesion usuario) {
        if (!usuario.isRecepcion()) {
            throw new AccesoDenegadoException();
        }
    }
}
