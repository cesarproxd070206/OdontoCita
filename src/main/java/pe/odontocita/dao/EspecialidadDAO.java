package pe.odontocita.dao;

import jakarta.persistence.EntityManager;
import java.util.List;
import pe.odontocita.modelo.Especialidad;

public class EspecialidadDAO {

    private final EntityManager em;

    public EspecialidadDAO(EntityManager em) {
        this.em = em;
    }

    /** activas = null trae todas. */
    public List<Especialidad> listar(Boolean activas) {
        return em.createQuery("""
                SELECT e FROM Especialidad e
                WHERE (:activas IS NULL OR e.activo = :activas)
                ORDER BY e.nombre""", Especialidad.class)
                .setParameter("activas", activas)
                .getResultList();
    }

    public Especialidad buscarPorId(int id) {
        return em.find(Especialidad.class, id);
    }

    public void registrar(Especialidad especialidad) {
        em.persist(especialidad);
    }

    /** La columna ignora tildes y mayúsculas: "ortodoncia" y "Ortodóncia" cuentan como la misma. */
    public boolean existeNombre(String nombre, Integer excluirId) {
        return em.createQuery("""
                SELECT COUNT(e) FROM Especialidad e
                WHERE e.nombre = :nombre AND (:excluir IS NULL OR e.id <> :excluir)""", Long.class)
                .setParameter("nombre", nombre)
                .setParameter("excluir", excluirId)
                .getSingleResult() > 0;
    }

    public long odontologosActivos(int idEspecialidad) {
        return em.createQuery("""
                SELECT COUNT(o) FROM Odontologo o
                WHERE o.especialidad.id = :id AND o.activo = true""", Long.class)
                .setParameter("id", idEspecialidad)
                .getSingleResult();
    }
}
