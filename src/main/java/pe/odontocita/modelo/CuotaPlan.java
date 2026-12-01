package pe.odontocita.modelo;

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
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Una cuota del plan. Mientras no se pague, los datos del cobro están vacíos. */
@Entity
@Table(name = "cuota_plan")
public class CuotaPlan {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cuota")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_plan", nullable = false)
    private PlanTratamiento plan;

    /** 1, 2, 3...: se cobran en ese orden. */
    @Column(nullable = false)
    private int numero;

    @Column(nullable = false)
    private LocalDate vence;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    @Column(name = "pagada_en")
    private LocalDateTime pagadaEn;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private MetodoPago metodo;

    /** Número de operación de Yape/Plin o voucher de tarjeta. */
    @Column(length = 100)
    private String referencia;

    /** Usuario de recepción que la cobró. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cobrado_por")
    private Usuario cobradoPor;

    public CuotaPlan() {
    }

    public CuotaPlan(int numero, LocalDate vence, BigDecimal monto) {
        this.numero = numero;
        this.vence = vence;
        this.monto = monto;
    }

    public boolean isPagada() {
        return pagadaEn != null;
    }

    /** Sin pagar y ya pasó su fecha. */
    public boolean isVencidaEl(LocalDate hoy) {
        return !isPagada() && vence.isBefore(hoy);
    }

    /** Registra el cobro: los cuatro datos van juntos, como exige chk_cuota_pago. */
    public void pagar(MetodoPago metodo, String referencia, Usuario quien, LocalDateTime ahora) {
        this.metodo = metodo;
        this.referencia = referencia;
        this.cobradoPor = quien;
        this.pagadaEn = ahora;
    }

    /** Número de la constancia de pago de esta cuota: CU-000012 (distinto de las de atención, C-000012). */
    public String getNumeroConstancia() {
        return id == null ? "" : String.format("CU-%06d", id);
    }

    public String getVenceTexto() {
        return vence == null ? "" : vence.format(FECHA);
    }

    public String getPagadaEnTexto() {
        return pagadaEn == null ? "" : pagadaEn.format(FECHA_HORA);
    }

    public Integer getId() {
        return id;
    }

    public PlanTratamiento getPlan() {
        return plan;
    }

    void setPlan(PlanTratamiento plan) {
        this.plan = plan;
    }

    public int getNumero() {
        return numero;
    }

    public LocalDate getVence() {
        return vence;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public LocalDateTime getPagadaEn() {
        return pagadaEn;
    }

    public MetodoPago getMetodo() {
        return metodo;
    }

    public String getReferencia() {
        return referencia;
    }

    public Usuario getCobradoPor() {
        return cobradoPor;
    }
}
