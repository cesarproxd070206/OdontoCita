package pe.odontocita.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import pe.odontocita.modelo.Atencion;
import pe.odontocita.modelo.EstadoPlan;
import pe.odontocita.modelo.PlanTratamiento;

/**
 * Consultas de los planes de tratamiento.
 * Un plan tiene dos listas (tratamientos y cuotas). Hibernate no trae dos listas con JOIN FETCH en una sola
 * consulta, así que se leen en dos: la segunda completa los mismos objetos que ya cargó la primera.
 */
public class PlanDAO {

    private final EntityManager em;

    public PlanDAO(EntityManager em) {
        this.em = em;
    }

    /** El plan con paciente, odontólogo, tratamientos y cuotas (con quién las cobró), o null. */
    public PlanTratamiento buscarPorId(int id) {
        PlanTratamiento plan = em.createQuery("""
                SELECT p FROM PlanTratamiento p
                JOIN FETCH p.paciente
                JOIN FETCH p.odontologo
                LEFT JOIN FETCH p.anuladoPor
                LEFT JOIN FETCH p.detalles d
                LEFT JOIN FETCH d.tratamiento
                WHERE p.id = :id""", PlanTratamiento.class)
                .setParameter("id", id)
                .getResultStream()
                .findFirst()
                .orElse(null);
        if (plan != null) {
            em.createQuery("""
                    SELECT p FROM PlanTratamiento p
                    LEFT JOIN FETCH p.cuotas c
                    LEFT JOIN FETCH c.cobradoPor
                    WHERE p.id = :id""", PlanTratamiento.class)
                    .setParameter("id", id)
                    .getResultList();
        }
        return plan;
    }

    /**
     * Lee el plan y bloquea su fila hasta que termine la transacción.
     * Cobrar una cuota, anular el plan y registrar o corregir una atención del plan pasan por aquí:
     * nunca ocurren a la vez sobre el mismo plan. Siempre es el último bloqueo que se toma.
     */
    public PlanTratamiento bloquear(int id) {
        return em.find(PlanTratamiento.class, id, LockModeType.PESSIMISTIC_WRITE);
    }

    public void registrar(PlanTratamiento plan) {
        em.persist(plan);  // sus tratamientos y cuotas se guardan con él (cascade)
    }

    /** Una página de planes, los más recientes primero. idOdontologo y estado null = todos. */
    public List<PlanTratamiento> listar(Integer idOdontologo, EstadoPlan estado, int inicio, int cantidad) {
        List<PlanTratamiento> planes = em.createQuery("""
                SELECT p FROM PlanTratamiento p
                JOIN FETCH p.paciente
                JOIN FETCH p.odontologo
                WHERE (:odontologo IS NULL OR p.odontologo.id = :odontologo)
                  AND (:estado IS NULL OR p.estado = :estado)
                ORDER BY p.creadoEn DESC, p.id DESC""", PlanTratamiento.class)
                .setParameter("odontologo", idOdontologo)
                .setParameter("estado", estado)
                .setFirstResult(inicio)
                .setMaxResults(cantidad)
                .getResultList();
        cargarCuotas(planes);
        return planes;
    }

    public long contar(Integer idOdontologo, EstadoPlan estado) {
        return em.createQuery("""
                SELECT COUNT(p) FROM PlanTratamiento p
                WHERE (:odontologo IS NULL OR p.odontologo.id = :odontologo)
                  AND (:estado IS NULL OR p.estado = :estado)""", Long.class)
                .setParameter("odontologo", idOdontologo)
                .setParameter("estado", estado)
                .getSingleResult();
    }

    /** Planes de un paciente (con sus cuotas), del más reciente al más antiguo. idOdontologo null = de todos. */
    public List<PlanTratamiento> dePaciente(int idPaciente, Integer idOdontologo) {
        List<PlanTratamiento> planes = em.createQuery("""
                SELECT p FROM PlanTratamiento p
                JOIN FETCH p.odontologo
                WHERE p.paciente.id = :paciente
                  AND (:odontologo IS NULL OR p.odontologo.id = :odontologo)
                ORDER BY p.creadoEn DESC, p.id DESC""", PlanTratamiento.class)
                .setParameter("paciente", idPaciente)
                .setParameter("odontologo", idOdontologo)
                .getResultList();
        cargarCuotas(planes);
        return planes;
    }

    /** Planes no anulados de ese paciente con ese odontólogo (donde se puede registrar una atención). */
    public List<PlanTratamiento> paraAtender(int idPaciente, int idOdontologo) {
        return em.createQuery("""
                SELECT p FROM PlanTratamiento p
                WHERE p.paciente.id = :paciente AND p.odontologo.id = :odontologo AND p.estado <> :anulado
                ORDER BY p.creadoEn DESC""", PlanTratamiento.class)
                .setParameter("paciente", idPaciente)
                .setParameter("odontologo", idOdontologo)
                .setParameter("anulado", EstadoPlan.ANULADO)
                .getResultList();
    }

    /** Completa las cuotas de varios planes en una sola consulta (en vez de una por plan). */
    private void cargarCuotas(List<PlanTratamiento> planes) {
        if (!planes.isEmpty()) {
            em.createQuery("SELECT p FROM PlanTratamiento p LEFT JOIN FETCH p.cuotas WHERE p IN :planes", PlanTratamiento.class)
                    .setParameter("planes", planes)
                    .getResultList();
        }
    }

    /**
     * Tratamiento -> cantidad ya hecha en las atenciones del plan.
     * excluirAtencion: al corregir una atención no se cuenta lo que ella misma tenía.
     */
    public Map<Integer, Integer> realizado(int idPlan, Integer excluirAtencion) {
        Map<Integer, Integer> hecho = new HashMap<>();
        for (Object[] fila : em.createQuery("""
                SELECT d.tratamiento.id, SUM(d.cantidad) FROM DetalleAtencion d
                WHERE d.atencion.plan.id = :plan
                  AND (:excluir IS NULL OR d.atencion.id <> :excluir)
                GROUP BY d.tratamiento.id""", Object[].class)
                .setParameter("plan", idPlan)
                .setParameter("excluir", excluirAtencion)
                .getResultList()) {
            hecho.put((Integer) fila[0], ((Number) fila[1]).intValue());
        }
        return hecho;
    }

    /** Atenciones hechas dentro del plan, con su cita. */
    public List<Atencion> atenciones(int idPlan) {
        return em.createQuery("""
                SELECT a FROM Atencion a
                JOIN FETCH a.cita
                WHERE a.plan.id = :plan
                ORDER BY a.fechaHora""", Atencion.class)
                .setParameter("plan", idPlan)
                .getResultList();
    }

    public boolean tieneAtenciones(int idPlan) {
        return em.createQuery("SELECT COUNT(a) FROM Atencion a WHERE a.plan.id = :plan", Long.class)
                .setParameter("plan", idPlan)
                .getSingleResult() > 0;
    }

    /** Suma de las cuotas cobradas entre las dos fechas (para el panel). */
    public BigDecimal cobradoEntre(LocalDateTime desde, LocalDateTime hasta) {
        return em.createQuery("""
                SELECT COALESCE(SUM(c.monto), 0) FROM CuotaPlan c
                WHERE c.pagadaEn >= :desde AND c.pagadaEn < :hasta""", BigDecimal.class)
                .setParameter("desde", desde)
                .setParameter("hasta", hasta)
                .getSingleResult();
    }
}
