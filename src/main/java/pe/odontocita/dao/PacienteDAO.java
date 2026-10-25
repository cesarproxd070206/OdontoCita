package pe.odontocita.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import pe.odontocita.modelo.Cita;
import pe.odontocita.modelo.EstadoCita;
import pe.odontocita.modelo.Paciente;

/**
 * Consultas de pacientes. Recibe el EntityManager de la capa de negocio:
 * así todas las operaciones de una transacción usan la misma conexión.
 */
public class PacienteDAO {

    private final EntityManager em;

    public PacienteDAO(EntityManager em) {
        this.em = em;
    }

    public Paciente buscarPorId(int id) {
        return em.find(Paciente.class, id);
    }

    /**
     * Lee al paciente y bloquea su fila hasta que termine la transacción.
     * Agendarle una cita y desactivarlo pasan por aquí: si ocurren a la vez, el segundo espera al primero.
     */
    public Paciente bloquear(int id) {
        return em.find(Paciente.class, id, LockModeType.PESSIMISTIC_WRITE);
    }

    /** Solo el id del paciente con ese DNI (o null), sin cargarlo: se carga después, ya bloqueado. */
    public Integer idPorDni(String dni) {
        return em.createQuery("SELECT p.id FROM Paciente p WHERE p.dni = :dni", Integer.class)
                .setParameter("dni", dni)
                .getResultStream()
                .findFirst()
                .orElse(null);
    }

    /** Pacientes activos por apellido, para la lista de sugerencias al agendar. */
    public List<Paciente> activos() {
        return em.createQuery("SELECT p FROM Paciente p WHERE p.activo = true ORDER BY p.apellidos, p.nombres", Paciente.class)
                .getResultList();
    }

    public void registrar(Paciente paciente) {
        em.persist(paciente);
    }

    /** ¿Ya hay otro paciente con ese DNI? (al editar se excluye el propio). */
    public boolean existeDni(String dni, Integer excluirId) {
        return em.createQuery("""
                SELECT COUNT(p) FROM Paciente p
                WHERE p.dni = :dni AND (:excluir IS NULL OR p.id <> :excluir)""", Long.class)
                .setParameter("dni", dni)
                .setParameter("excluir", excluirId)
                .getSingleResult() > 0;
    }

    /**
     * Pacientes que coinciden con todas las palabras buscadas (en nombres, apellidos o DNI).
     * activo = null trae activos e inactivos. idOdontologo != null deja solo los que tienen citas con él.
     */
    public List<Paciente> buscar(String[] palabras, Boolean activo, Integer idOdontologo, int inicio, int cantidad) {
        return consulta("SELECT p", " ORDER BY p.apellidos, p.nombres", Paciente.class, palabras, activo, idOdontologo)
                .setFirstResult(inicio)
                .setMaxResults(cantidad)
                .getResultList();
    }

    public long contar(String[] palabras, Boolean activo, Integer idOdontologo) {
        return consulta("SELECT COUNT(p)", "", Long.class, palabras, activo, idOdontologo).getSingleResult();
    }

    /** Arma la misma condición para la búsqueda y para el conteo, con parámetros (nunca concatena lo escrito). */
    private <T> TypedQuery<T> consulta(String select, String orden, Class<T> tipo,
                                       String[] palabras, Boolean activo, Integer idOdontologo) {
        StringBuilder jpql = new StringBuilder(select).append(" FROM Paciente p WHERE 1 = 1");
        if (activo != null) {
            jpql.append(" AND p.activo = :activo");
        }
        if (idOdontologo != null) {
            jpql.append(" AND EXISTS (SELECT c.id FROM Cita c WHERE c.paciente = p AND c.odontologo.id = :odontologo)");
        }
        for (int i = 0; i < palabras.length; i++) {
            jpql.append(" AND (p.nombres LIKE :p").append(i).append(" ESCAPE '\\'")
                .append(" OR p.apellidos LIKE :p").append(i).append(" ESCAPE '\\'")
                .append(" OR p.dni LIKE :p").append(i).append(" ESCAPE '\\')");
        }
        jpql.append(orden);

        TypedQuery<T> q = em.createQuery(jpql.toString(), tipo);
        if (activo != null) {
            q.setParameter("activo", activo);
        }
        if (idOdontologo != null) {
            q.setParameter("odontologo", idOdontologo);
        }
        for (int i = 0; i < palabras.length; i++) {
            q.setParameter("p" + i, "%" + escaparLike(palabras[i]) + "%");
        }
        return q;
    }

    /** Si el usuario escribe % o _, se buscan como texto y no como comodines de LIKE. */
    static String escaparLike(String texto) {
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    public boolean tieneCitaCon(int idPaciente, int idOdontologo) {
        return em.createQuery("""
                SELECT COUNT(c) FROM Cita c
                WHERE c.paciente.id = :paciente AND c.odontologo.id = :odontologo""", Long.class)
                .setParameter("paciente", idPaciente)
                .setParameter("odontologo", idOdontologo)
                .getSingleResult() > 0;
    }

    /** Citas PROGRAMADAS que todavía no empiezan (impiden desactivar al paciente, RN11). */
    public long citasPendientes(int idPaciente, LocalDate hoy, LocalTime ahora) {
        return em.createQuery("""
                SELECT COUNT(c) FROM Cita c
                WHERE c.paciente.id = :paciente AND c.estado = :programada
                  AND (c.fecha > :hoy OR (c.fecha = :hoy AND c.horaInicio >= :ahora))""", Long.class)
                .setParameter("paciente", idPaciente)
                .setParameter("programada", EstadoCita.PROGRAMADA)
                .setParameter("hoy", hoy)
                .setParameter("ahora", ahora)
                .getSingleResult();
    }

    /** Historial de citas, de la más reciente a la más antigua, con el odontólogo ya cargado. */
    public List<Cita> historial(int idPaciente, Integer idOdontologo) {
        return em.createQuery("""
                SELECT c FROM Cita c JOIN FETCH c.odontologo
                WHERE c.paciente.id = :paciente
                  AND (:odontologo IS NULL OR c.odontologo.id = :odontologo)
                ORDER BY c.fecha DESC, c.horaInicio DESC""", Cita.class)
                .setParameter("paciente", idPaciente)
                .setParameter("odontologo", idOdontologo)
                .getResultList();
    }
}
