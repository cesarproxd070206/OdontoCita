package pe.odontocita.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import pe.odontocita.modelo.Cita;
import pe.odontocita.modelo.EstadoCita;

public class CitaDAO {

    private final EntityManager em;

    public CitaDAO(EntityManager em) {
        this.em = em;
    }

    /** Agenda de un día, con paciente y odontólogo ya cargados (JOIN FETCH). Si idOdontologo es null, de todos. */
    public List<Cita> agenda(LocalDate fecha, Integer idOdontologo) {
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

    public Cita buscarPorId(int id) {
        return em.createQuery("""
                SELECT c FROM Cita c
                JOIN FETCH c.paciente
                JOIN FETCH c.odontologo
                WHERE c.id = :id""", Cita.class)
                .setParameter("id", id)
                .getResultStream()
                .findFirst()
                .orElse(null);
    }

    /**
     * Solo el id del odontólogo de la cita, sin cargar la cita.
     * Así la cita se lee recién después de bloquear al odontólogo, con los datos ya confirmados por otros.
     */
    public Integer odontologoDe(int idCita) {
        return em.createQuery("SELECT c.odontologo.id FROM Cita c WHERE c.id = :id", Integer.class)
                .setParameter("id", idCita)
                .getResultStream()
                .findFirst()
                .orElse(null);
    }

    /** Lee la cita y bloquea su fila hasta que termine la transacción. */
    public Cita bloquear(int id) {
        return em.find(Cita.class, id, LockModeType.PESSIMISTIC_WRITE);
    }

    /**
     * Bloquea primero al odontólogo de la cita y después la cita, siempre en ese orden (o null si no existe).
     * Todo lo que cambia una cita (reprogramar, cancelar, inasistencia, registrar su atención) pasa por aquí.
     * La cita se lee recién después del bloqueo: si otra persona la acaba de cambiar, se ve su cambio.
     */
    public Cita bloquearConSuOdontologo(int id) {
        Integer idOdontologo = odontologoDe(id);
        if (idOdontologo == null) {
            return null;
        }
        new OdontologoDAO(em).bloquear(idOdontologo);
        return bloquear(id);
    }

    /** Citas que ocupan la agenda del odontólogo ese día (programadas y atendidas), para buscar cruces (RN01). */
    public List<Cita> ocupadas(int idOdontologo, LocalDate fecha) {
        return em.createQuery("""
                SELECT c FROM Cita c
                JOIN FETCH c.paciente
                WHERE c.odontologo.id = :odontologo AND c.fecha = :fecha AND c.estado IN :estados
                ORDER BY c.horaInicio""", Cita.class)
                .setParameter("odontologo", idOdontologo)
                .setParameter("fecha", fecha)
                .setParameter("estados", List.of(EstadoCita.PROGRAMADA, EstadoCita.ATENDIDA))
                .getResultList();
    }

    public void registrar(Cita cita) {
        em.persist(cita);
    }
}
