package pe.odontocita.modelo;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import pe.odontocita.util.Reloj;

/**
 * Maestro: el plan de tratamiento de un paciente con un odontólogo.
 * Tiene dos detalles que se guardan con él (cascade): los tratamientos presupuestados y las cuotas.
 */
@Entity
@Table(name = "plan_tratamiento")
public class PlanTratamiento {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_plan")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_paciente", nullable = false)
    private Paciente paciente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_odontologo", nullable = false)
    private Odontologo odontologo;

    /** Dato clínico: recepción y el administrador no lo ven. */
    @Column(length = 500)
    private String diagnostico;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    /** Suma de los detalles y, a la vez, de las cuotas. Lo calcula el servidor. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(name = "numero_cuotas", nullable = false)
    private int numeroCuotas;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EstadoPlan estado = EstadoPlan.VIGENTE;

    @Column(name = "motivo_anulacion", length = 200)
    private String motivoAnulacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "anulado_por")
    private Usuario anuladoPor;

    @Column(name = "anulado_en")
    private LocalDateTime anuladoEn;

    @Version
    @Column(nullable = false)
    private int version;

    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<DetallePlan> detalles = new ArrayList<>();

    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("numero")
    private List<CuotaPlan> cuotas = new ArrayList<>();

    @PrePersist
    void alCrear() {
        if (creadoEn == null) {
            creadoEn = Reloj.ahora();
        }
    }

    public void agregarDetalle(DetallePlan detalle) {
        detalle.setPlan(this);
        detalles.add(detalle);
    }

    public void agregarCuota(CuotaPlan cuota) {
        cuota.setPlan(this);
        cuotas.add(cuota);
    }

    /** El total es la suma de cantidad × precio de cada detalle. */
    public void recalcularTotal() {
        BigDecimal suma = BigDecimal.ZERO;
        for (DetallePlan d : detalles) {
            suma = suma.add(d.getSubtotal());
        }
        total = suma;
    }

    /** Lo que ya se cobró: la suma de las cuotas pagadas. */
    public BigDecimal getPagado() {
        BigDecimal suma = BigDecimal.ZERO;
        for (CuotaPlan c : cuotas) {
            if (c.isPagada()) {
                suma = suma.add(c.getMonto());
            }
        }
        return suma;
    }

    public BigDecimal getSaldo() {
        return total.subtract(getPagado());
    }

    public int getCuotasPagadas() {
        int pagadas = 0;
        for (CuotaPlan c : cuotas) {
            if (c.isPagada()) {
                pagadas++;
            }
        }
        return pagadas;
    }

    /** La próxima cuota por cobrar (la de menor número sin pagar), o null si ya no queda ninguna. */
    public CuotaPlan getSiguienteCuota() {
        for (CuotaPlan c : cuotas) {
            if (!c.isPagada()) {
                return c;
            }
        }
        return null;
    }

    /** ¿La próxima cuota ya pasó su fecha? Para avisarlo en la lista. */
    public boolean tieneCuotaVencidaEl(LocalDate hoy) {
        CuotaPlan siguiente = getSiguienteCuota();
        return siguiente != null && siguiente.isVencidaEl(hoy);
    }

    /** Si ya no queda ninguna cuota por cobrar, el plan pasa a PAGADO. */
    public void actualizarEstado() {
        if (estado == EstadoPlan.VIGENTE && getSiguienteCuota() == null) {
            estado = EstadoPlan.PAGADO;
        }
    }

    /** Lo anula con su motivo, quién y cuándo (los cuatro datos juntos, como exige chk_plan_anulacion). */
    public void anular(String motivo, Usuario quien, LocalDateTime ahora) {
        estado = EstadoPlan.ANULADO;
        motivoAnulacion = motivo;
        anuladoPor = quien;
        anuladoEn = ahora;
    }

    public boolean isVigente() {
        return estado == EstadoPlan.VIGENTE;
    }

    public boolean isAnulado() {
        return estado == EstadoPlan.ANULADO;
    }

    /** Tratamiento -> cantidad presupuestada. */
    public Map<Integer, Integer> getPlanificado() {
        Map<Integer, Integer> cantidades = new HashMap<>();
        for (DetallePlan d : detalles) {
            cantidades.put(d.getTratamiento().getId(), d.getCantidad());
        }
        return cantidades;
    }

    /** Tratamiento -> precio guardado en el plan (las atenciones del plan se valorizan con este). */
    public Map<Integer, BigDecimal> getPrecios() {
        Map<Integer, BigDecimal> precios = new HashMap<>();
        for (DetallePlan d : detalles) {
            precios.put(d.getTratamiento().getId(), d.getPrecioUnitario());
        }
        return precios;
    }

    /** Tratamiento -> nombre, para los mensajes. */
    public Map<Integer, String> getNombres() {
        Map<Integer, String> nombres = new HashMap<>();
        for (DetallePlan d : detalles) {
            nombres.put(d.getTratamiento().getId(), d.getTratamiento().getNombre());
        }
        return nombres;
    }

    /** "N.º 7". */
    public String getNumeroTexto() {
        return id == null ? "" : "N.º " + id;
    }

    public String getCreadoEnTexto() {
        return creadoEn == null ? "" : creadoEn.format(FECHA);
    }

    public String getAnuladoEnTexto() {
        return anuladoEn == null ? "" : anuladoEn.format(FECHA_HORA);
    }

    public Integer getId() {
        return id;
    }

    public Paciente getPaciente() {
        return paciente;
    }

    public void setPaciente(Paciente paciente) {
        this.paciente = paciente;
    }

    public Odontologo getOdontologo() {
        return odontologo;
    }

    public void setOdontologo(Odontologo odontologo) {
        this.odontologo = odontologo;
    }

    public String getDiagnostico() {
        return diagnostico;
    }

    public void setDiagnostico(String diagnostico) {
        this.diagnostico = diagnostico;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public int getNumeroCuotas() {
        return numeroCuotas;
    }

    public void setNumeroCuotas(int numeroCuotas) {
        this.numeroCuotas = numeroCuotas;
    }

    public EstadoPlan getEstado() {
        return estado;
    }

    public String getMotivoAnulacion() {
        return motivoAnulacion;
    }

    public Usuario getAnuladoPor() {
        return anuladoPor;
    }

    public LocalDateTime getAnuladoEn() {
        return anuladoEn;
    }

    public int getVersion() {
        return version;
    }

    public List<DetallePlan> getDetalles() {
        return detalles;
    }

    public List<CuotaPlan> getCuotas() {
        return cuotas;
    }
}
