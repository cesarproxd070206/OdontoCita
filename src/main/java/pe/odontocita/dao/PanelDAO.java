package pe.odontocita.dao;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import pe.odontocita.modelo.Cita;
import pe.odontocita.modelo.EstadoCita;
import pe.odontocita.modelo.EstadoPago;
import pe.odontocita.util.JPA;

/** Cifras y listas del panel de inicio. Si idOdontologo es null, cuenta a todos los odontólogos. */
public class PanelDAO {

    public long pacientesActivos() {
        try (EntityManager em = JPA.em()) {
            return em.createQuery("SELECT COUNT(p) FROM Paciente p WHERE p.activo = true", Long.class)
                    .getSingleResult();
        }
    }

    public long contarCitas(LocalDate fecha, EstadoCita estado, Integer idOdontologo) {
        try (EntityManager em = JPA.em()) {
            return em.createQuery("""
                    SELECT COUNT(c) FROM Cita c
                    WHERE c.fecha = :fecha AND c.estado = :estado
                      AND (:odontologo IS NULL OR c.odontologo.id = :odontologo)""", Long.class)
                    .setParameter("fecha", fecha)
                    .setParameter("estado", estado)
                    .setParameter("odontologo", idOdontologo)
                    .getSingleResult();
        }
    }

    public long atencionesPorCobrar() {
        try (EntityManager em = JPA.em()) {
            return em.createQuery("SELECT COUNT(a) FROM Atencion a WHERE a.estadoPago = :estado", Long.class)
                    .setParameter("estado", EstadoPago.PENDIENTE)
                    .getSingleResult();
        }
    }

    public BigDecimal ingresosDelMes(YearMonth mes) {
        try (EntityManager em = JPA.em()) {
            return em.createQuery("""
                    SELECT COALESCE(SUM(p.monto), 0) FROM Pago p
                    WHERE p.fechaHora >= :desde AND p.fechaHora < :hasta""", BigDecimal.class)
                    .setParameter("desde", mes.atDay(1).atStartOfDay())
                    .setParameter("hasta", mes.plusMonths(1).atDay(1).atStartOfDay())
                    .getSingleResult();
        }
    }

    /** Citas del día con paciente y odontólogo ya cargados (JOIN FETCH), para mostrarlas en el JSP. */
    public List<Cita> citasDelDia(LocalDate fecha, Integer idOdontologo) {
        try (EntityManager em = JPA.em()) {
            return em.createQuery("""
                    SELECT c FROM Cita c
                    JOIN FETCH c.paciente
                    JOIN FETCH c.odontologo
                    WHERE c.fecha = :fecha
                      AND (:odontologo IS NULL OR c.odontologo.id = :odontologo)
                    ORDER BY c.horaInicio, c.odontologo.apellidos""", Cita.class)
                    .setParameter("fecha", fecha)
                    .setParameter("odontologo", idOdontologo)
                    .getResultList();
        }
    }
}
