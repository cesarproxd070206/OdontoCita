package pe.odontocita.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import pe.odontocita.modelo.EstadoCita;
import pe.odontocita.modelo.Odontologo;

public class OdontologoDAO {

    private final EntityManager em;

    public OdontologoDAO(EntityManager em) {
        this.em = em;
    }

    /** Todos, con su especialidad y su cuenta ya cargadas (para la lista). */
    public List<Odontologo> listar() {
        return em.createQuery("""
                SELECT o FROM Odontologo o
                JOIN FETCH o.especialidad JOIN FETCH o.usuario
                ORDER BY o.apellidos, o.nombres""", Odontologo.class)
                .getResultList();
    }

    /** Solo los activos, con su especialidad (para elegir en la agenda). */
    public List<Odontologo> activos() {
        return em.createQuery("""
                SELECT o FROM Odontologo o
                JOIN FETCH o.especialidad
                WHERE o.activo = true
                ORDER BY o.apellidos, o.nombres""", Odontologo.class)
                .getResultList();
    }

    public Odontologo buscarPorId(int id) {
        return em.createQuery("""
                SELECT o FROM Odontologo o
                JOIN FETCH o.especialidad JOIN FETCH o.usuario
                WHERE o.id = :id""", Odontologo.class)
                .setParameter("id", id)
                .getResultStream()
                .findFirst()
                .orElse(null);
    }

    /**
     * Lee al odontólogo y bloquea su fila hasta que termine la transacción.
     * Todo lo que cambia su disponibilidad (horarios, desactivarlo, agendar, reprogramar o cambiar el estado de una cita) pasa por aquí:
     * así dos operaciones sobre el mismo odontólogo nunca se cruzan, la segunda espera a la primera.
     */
    public Odontologo bloquear(int id) {
        return em.find(Odontologo.class, id, LockModeType.PESSIMISTIC_WRITE);
    }

    public void registrar(Odontologo odontologo) {
        em.persist(odontologo);
    }

    public boolean existeCop(String cop, Integer excluirId) {
        return em.createQuery("""
                SELECT COUNT(o) FROM Odontologo o
                WHERE o.cop = :cop AND (:excluir IS NULL OR o.id <> :excluir)""", Long.class)
                .setParameter("cop", cop)
                .setParameter("excluir", excluirId)
                .getSingleResult() > 0;
    }

    /** Citas PROGRAMADAS que todavía no empiezan (impiden desactivarlo, RN11). */
    public long citasPendientes(int idOdontologo, LocalDate hoy, LocalTime ahora) {
        return em.createQuery("""
                SELECT COUNT(c) FROM Cita c
                WHERE c.odontologo.id = :odontologo AND c.estado = :programada
                  AND (c.fecha > :hoy OR (c.fecha = :hoy AND c.horaInicio >= :ahora))""", Long.class)
                .setParameter("odontologo", idOdontologo)
                .setParameter("programada", EstadoCita.PROGRAMADA)
                .setParameter("hoy", hoy)
                .setParameter("ahora", ahora)
                .getSingleResult();
    }
}
