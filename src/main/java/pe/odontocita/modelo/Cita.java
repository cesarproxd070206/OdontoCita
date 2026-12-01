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
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.LocalDateTime;
import java.time.LocalTime;
import pe.odontocita.util.Reloj;

@Entity
@Table(name = "cita")
public class Cita {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cita")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_paciente", nullable = false)
    private Paciente paciente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_odontologo", nullable = false)
    private Odontologo odontologo;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    @Column(name = "hora_fin", nullable = false)
    private LocalTime horaFin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EstadoCita estado = EstadoCita.PROGRAMADA;

    @Column(length = 200)
    private String motivo;

    /** Solo se llena cuando la cita se cancela (RF09). */
    @Column(name = "motivo_cancelacion", length = 200)
    private String motivoCancelacion;

    /** Usuario de recepción que la canceló. Vacío mientras no esté cancelada. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cancelado_por")
    private Usuario canceladoPor;

    @Column(name = "cancelado_en")
    private LocalDateTime canceladoEn;

    /** Usuario de recepción que registró la cita. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "creado_por", nullable = false)
    private Usuario creadoPor;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    /** Fecha como 24/10/2026, para mostrarla en las páginas. */
    public String getFechaTexto() {
        return fecha == null ? "" : fecha.format(FECHA);
    }

    /** "08:00–08:30". */
    public String getHorasTexto() {
        return horaInicio + "–" + horaFin;
    }

    /** Minutos que dura la cita. */
    public long getDuracion() {
        return Duration.between(horaInicio, horaFin).toMinutes();
    }

    /** RN04: solo una cita PROGRAMADA cambia de fecha o de estado. */
    public boolean isProgramada() {
        return estado == EstadoCita.PROGRAMADA;
    }

    /** Se cancela si está programada y todavía no empieza. Si ya pasó y el paciente no vino, es inasistencia. */
    public boolean puedeCancelar(LocalDateTime ahora) {
        return isProgramada() && ahora.isBefore(fecha.atTime(horaInicio));
    }

    /** RN04: la atención se registra desde que empieza la cita (no antes). */
    public boolean puedeAtender(LocalDateTime ahora) {
        return isProgramada() && !ahora.isBefore(fecha.atTime(horaInicio));
    }

    /** RN04: la inasistencia se marca recién cuando pasó la hora de fin. */
    public boolean puedeMarcarInasistencia(LocalDateTime ahora) {
        return isProgramada() && !ahora.isBefore(fecha.atTime(horaFin));
    }

    /**
     * RF09: la cancela con su motivo, quién lo hizo y cuándo. Los cuatro datos cambian juntos
     * porque la base no acepta una cita cancelada a medias (chk_cita_cancelacion).
     */
    public void cancelar(String motivo, Usuario quien, LocalDateTime ahora) {
        estado = EstadoCita.CANCELADA;
        motivoCancelacion = motivo;
        canceladoPor = quien;
        canceladoEn = ahora;
    }

    /** "24/10/2026 09:15", o "" si no está cancelada. */
    public String getCanceladoEnTexto() {
        return canceladoEn == null ? "" : canceladoEn.format(FECHA_HORA);
    }

    @PrePersist
    void alCrear() {
        if (creadoEn == null) {
            creadoEn = Reloj.ahora();
        }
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

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(LocalTime horaInicio) {
        this.horaInicio = horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public void setHoraFin(LocalTime horaFin) {
        this.horaFin = horaFin;
    }

    public EstadoCita getEstado() {
        return estado;
    }

    public void setEstado(EstadoCita estado) {
        this.estado = estado;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public String getMotivoCancelacion() {
        return motivoCancelacion;
    }

    public Usuario getCanceladoPor() {
        return canceladoPor;
    }

    public LocalDateTime getCanceladoEn() {
        return canceladoEn;
    }

    public Usuario getCreadoPor() {
        return creadoPor;
    }

    public void setCreadoPor(Usuario creadoPor) {
        this.creadoPor = creadoPor;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }
}
