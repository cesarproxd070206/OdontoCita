package pe.odontocita.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.List;
import pe.odontocita.modelo.Atencion;
import pe.odontocita.modelo.EstadoPago;

public class AtencionDAO {

    private final EntityManager em;

    public AtencionDAO(EntityManager em) {
        this.em = em;
    }

    /** La atención con su cita, paciente, odontólogo y detalles con su tratamiento, en una sola consulta. */
    public Atencion buscarPorId(int id) {
        return em.createQuery("""
                SELECT a FROM Atencion a
                JOIN FETCH a.cita c
                JOIN FETCH c.paciente
                JOIN FETCH c.odontologo
                LEFT JOIN FETCH a.plan
                LEFT JOIN FETCH a.detalles d
                LEFT JOIN FETCH d.tratamiento
                WHERE a.id = :id""", Atencion.class)
                .setParameter("id", id)
                .getResultStream()
                .findFirst()
                .orElse(null);
    }

    /** El id de la atención de una cita, o null si todavía no tiene (una cita tiene como máximo una, RN05). */
    public Integer idPorCita(int idCita) {
        return em.createQuery("SELECT a.id FROM Atencion a WHERE a.cita.id = :cita", Integer.class)
                .setParameter("cita", idCita)
                .getResultStream()
                .findFirst()
                .orElse(null);
    }

    /**
     * Lee la atención y bloquea su fila hasta que termine la transacción.
     * Corregirla y cobrarla (Parte 7) pasan por aquí: nunca ocurren a la vez.
     */
    public Atencion bloquear(int id) {
        return em.find(Atencion.class, id, LockModeType.PESSIMISTIC_WRITE);
    }

    /**
     * Sube la versión (@Version) aunque solo hayan cambiado los detalles.
     * Así quien todavía tenga abierto el formulario viejo se entera de que la atención cambió.
     */
    public void subirVersion(Atencion atencion) {
        em.lock(atencion, LockModeType.PESSIMISTIC_FORCE_INCREMENT);
    }

    public void registrar(Atencion atencion) {
        em.persist(atencion);
    }

    /** Una página de atenciones, las más recientes primero. idOdontologo y estado null = todos. */
    public List<Atencion> listar(Integer idOdontologo, EstadoPago estado, int inicio, int cantidad) {
        return em.createQuery("""
                SELECT a FROM Atencion a
                JOIN FETCH a.cita c
                JOIN FETCH c.paciente
                JOIN FETCH c.odontologo
                WHERE (:odontologo IS NULL OR c.odontologo.id = :odontologo)
                  AND (:estado IS NULL OR a.estadoPago = :estado)
                ORDER BY a.fechaHora DESC, a.id DESC""", Atencion.class)
                .setParameter("odontologo", idOdontologo)
                .setParameter("estado", estado)
                .setFirstResult(inicio)
                .setMaxResults(cantidad)
                .getResultList();
    }

    public long contar(Integer idOdontologo, EstadoPago estado) {
        return em.createQuery("""
                SELECT COUNT(a) FROM Atencion a
                WHERE (:odontologo IS NULL OR a.cita.odontologo.id = :odontologo)
                  AND (:estado IS NULL OR a.estadoPago = :estado)""", Long.class)
                .setParameter("odontologo", idOdontologo)
                .setParameter("estado", estado)
                .getSingleResult();
    }
}
