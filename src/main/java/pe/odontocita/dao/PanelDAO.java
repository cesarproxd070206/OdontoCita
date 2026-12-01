package pe.odontocita.dao;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import pe.odontocita.modelo.Cita;
import pe.odontocita.modelo.EstadoCita;
import pe.odontocita.modelo.EstadoPago;

/** Cifras y listas del panel de inicio. Si idOdontologo es null, cuenta a todos los odontólogos. */
public class PanelDAO {

    private final EntityManager em;

    public PanelDAO(EntityManager em) {
        this.em = em;
    }

    public long pacientesActivos() {
        return em.createQuery("SELECT COUNT(p) FROM Paciente p WHERE p.activo = true", Long.class)
                .getSingleResult();
    }

    public long contarCitas(LocalDate fecha, EstadoCita estado, Integer idOdontologo) {
        return em.createQuery("""
                SELECT COUNT(c) FROM Cita c
                WHERE c.fecha = :fecha AND c.estado = :estado
                  AND (:odontologo IS NULL OR c.odontologo.id = :odontologo)""", Long.class)
                .setParameter("fecha", fecha)
                .setParameter("estado", estado)
                .setParameter("odontologo", idOdontologo)
                .getSingleResult();
    }

    public long atencionesPorCobrar() {
        return em.createQuery("SELECT COUNT(a) FROM Atencion a WHERE a.estadoPago = :estado", Long.class)
                .setParameter("estado", EstadoPago.PENDIENTE)
                .getSingleResult();
    }

    /** Lo cobrado en el mes: cobros de atenciones más cuotas de planes. */
    public BigDecimal ingresosDelMes(YearMonth mes) {
        return cobrosDelMes(mes).add(new PlanDAO(em).cobradoEntre(mes.atDay(1).atStartOfDay(),
                mes.plusMonths(1).atDay(1).atStartOfDay()));
    }

    private BigDecimal cobrosDelMes(YearMonth mes) {
        return em.createQuery("""
                SELECT COALESCE(SUM(p.monto), 0) FROM Pago p
                WHERE p.fechaHora >= :desde AND p.fechaHora < :hasta""", BigDecimal.class)
                .setParameter("desde", mes.atDay(1).atStartOfDay())
                .setParameter("hasta", mes.plusMonths(1).atDay(1).atStartOfDay())
                .getSingleResult();
    }

    /** Citas del día con paciente y odontólogo ya cargados (JOIN FETCH), para mostrarlas en el JSP. */
    public List<Cita> citasDelDia(LocalDate fecha, Integer idOdontologo) {
        return new CitaDAO(em).agenda(fecha, idOdontologo);
    }
}
