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
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import pe.odontocita.util.Reloj;

/** Maestro: la atención de una cita. Sus detalles se guardan junto con ella (cascade). */
@Entity
@Table(name = "atencion")
public class Atencion {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_atencion")
    private Integer id;

    /** Una cita tiene como máximo una atención (RN05). */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_cita", nullable = false, unique = true)
    private Cita cita;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    /** Datos clínicos: recepción no los ve. */
    @Column(length = 500)
    private String observaciones;

    /** Suma de cantidad x precio de los detalles; lo calcula el servidor (RN07). */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_pago", nullable = false, length = 10)
    private EstadoPago estadoPago = EstadoPago.PENDIENTE;

    /** Plan que cubre esta atención; vacío si se cobra aparte. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_plan")
    private PlanTratamiento plan;

    /** Si dos personas la modifican a la vez, la segunda recibe un error en vez de pisar la primera. */
    @Version
    @Column(nullable = false)
    private int version;

    /** Ordenados como se registraron. */
    @OneToMany(mappedBy = "atencion", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<DetalleAtencion> detalles = new ArrayList<>();

    @PrePersist
    void alCrear() {
        if (fechaHora == null) {
            fechaHora = Reloj.ahora();
        }
    }

    /** Agrega un detalle y lo enlaza con esta atención. */
    public void agregarDetalle(DetalleAtencion detalle) {
        detalle.setAtencion(this);
        detalles.add(detalle);
    }

    /** "25/10/2026 09:40", para mostrarla en las páginas. */
    public String getFechaHoraTexto() {
        return fechaHora == null ? "" : fechaHora.format(FECHA_HORA);
    }

    /** Quita un detalle; con orphanRemoval, JPA lo borra de la base al confirmar. */
    public void quitarDetalle(DetalleAtencion detalle) {
        detalles.remove(detalle);
        detalle.setAtencion(null);
    }

    /** Por cobrar: solo esta se cobra en /pagos. */
    public boolean isPendiente() {
        return estadoPago == EstadoPago.PENDIENTE;
    }

    /** RN09: se corrige mientras no esté cobrada (por cobrar o cubierta por un plan). */
    public boolean isCorregible() {
        return estadoPago != EstadoPago.PAGADA;
    }

    public boolean isCubierta() {
        return estadoPago == EstadoPago.CUBIERTA;
    }

    /** La deja dentro del plan: no se cobra aparte (chk_atencion_plan exige los dos datos juntos). */
    public void cubrirCon(PlanTratamiento plan) {
        this.plan = plan;
        this.estadoPago = EstadoPago.CUBIERTA;
    }

    public PlanTratamiento getPlan() {
        return plan;
    }

    /** RN07: el total es la suma de cantidad × precio de cada detalle. Lo calcula el servidor, no el navegador. */
    public void recalcularTotal() {
        BigDecimal suma = BigDecimal.ZERO;
        for (DetalleAtencion d : detalles) {
            suma = suma.add(d.getSubtotal());
        }
        total = suma;
    }

    public Integer getId() {
        return id;
    }

    public Cita getCita() {
        return cita;
    }

    public void setCita(Cita cita) {
        this.cita = cita;
    }

    /** El odontólogo de la atención es el de su cita; no se guarda dos veces. */
    public Odontologo getOdontologo() {
        return cita == null ? null : cita.getOdontologo();
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public EstadoPago getEstadoPago() {
        return estadoPago;
    }

    public void setEstadoPago(EstadoPago estadoPago) {
        this.estadoPago = estadoPago;
    }

    public int getVersion() {
        return version;
    }

    public List<DetalleAtencion> getDetalles() {
        return detalles;
    }
}
