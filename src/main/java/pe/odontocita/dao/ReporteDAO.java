package pe.odontocita.dao;

import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Consultas de los reportes. Devuelven solo los números que el reporte necesita (proyecciones a records),
 * no entidades completas.
 */
public class ReporteDAO {

    private final EntityManager em;

    public ReporteDAO(EntityManager em) {
        this.em = em;
    }

    /**
     * RF15: ingresos por tratamiento de las atenciones COBRADAS entre las dos fechas (por la fecha del pago, T11).
     * Usa el precio guardado en cada detalle (RN06): si después cambia el catálogo, el reporte no cambia.
     * Las atenciones por cobrar no entran porque no tienen pago.
     */
    public List<IngresoTratamiento> ingresosPorTratamiento(LocalDateTime desde, LocalDateTime hasta) {
        return em.createQuery("""
                SELECT new pe.odontocita.dao.IngresoTratamiento(
                       t.nombre, SUM(d.cantidad), SUM(d.cantidad * d.precioUnitario))
                FROM Pago p
                JOIN p.atencion a
                JOIN a.detalles d
                JOIN d.tratamiento t
                WHERE p.fechaHora >= :desde AND p.fechaHora < :hasta
                GROUP BY t.nombre
                ORDER BY SUM(d.cantidad * d.precioUnitario) DESC, t.nombre""", IngresoTratamiento.class)
                .setParameter("desde", desde)
                .setParameter("hasta", hasta)
                .getResultList();
    }

    /** Cuántas cuotas de planes y cuánto dinero por cada medio de pago entre las dos fechas. */
    public List<CobroPorMetodo> cuotasPorMetodo(LocalDateTime desde, LocalDateTime hasta) {
        return em.createQuery("""
                SELECT new pe.odontocita.dao.CobroPorMetodo(c.metodo, COUNT(c), SUM(c.monto))
                FROM CuotaPlan c
                WHERE c.pagadaEn >= :desde AND c.pagadaEn < :hasta
                GROUP BY c.metodo""", CobroPorMetodo.class)
                .setParameter("desde", desde)
                .setParameter("hasta", hasta)
                .getResultList();
    }

    /** Cuántos cobros y cuánto dinero por cada medio de pago entre las dos fechas. */
    public List<CobroPorMetodo> cobrosPorMetodo(LocalDateTime desde, LocalDateTime hasta) {
        return em.createQuery("""
                SELECT new pe.odontocita.dao.CobroPorMetodo(p.metodo, COUNT(p), SUM(p.monto))
                FROM Pago p
                WHERE p.fechaHora >= :desde AND p.fechaHora < :hasta
                GROUP BY p.metodo""", CobroPorMetodo.class)
                .setParameter("desde", desde)
                .setParameter("hasta", hasta)
                .getResultList();
    }
}
