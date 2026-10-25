package pe.odontocita.dao;

import jakarta.persistence.EntityManager;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import pe.odontocita.modelo.Tratamiento;

public class TratamientoDAO {

    private final EntityManager em;

    public TratamientoDAO(EntityManager em) {
        this.em = em;
    }

    /** activos = null trae todos. */
    public List<Tratamiento> listar(Boolean activos) {
        return em.createQuery("""
                SELECT t FROM Tratamiento t
                WHERE (:activos IS NULL OR t.activo = :activos)
                ORDER BY t.nombre""", Tratamiento.class)
                .setParameter("activos", activos)
                .getResultList();
    }

    /** Los tratamientos con esos ids, por id (para armar los detalles de una atención). */
    public Map<Integer, Tratamiento> porIds(Collection<Integer> ids) {
        Map<Integer, Tratamiento> porId = new HashMap<>();
        if (ids.isEmpty()) {
            return porId;
        }
        for (Tratamiento t : em.createQuery("SELECT t FROM Tratamiento t WHERE t.id IN :ids", Tratamiento.class)
                .setParameter("ids", ids)
                .getResultList()) {
            porId.put(t.getId(), t);
        }
        return porId;
    }

    public Tratamiento buscarPorId(int id) {
        return em.find(Tratamiento.class, id);
    }

    public void registrar(Tratamiento tratamiento) {
        em.persist(tratamiento);
    }

    public boolean existeNombre(String nombre, Integer excluirId) {
        return em.createQuery("""
                SELECT COUNT(t) FROM Tratamiento t
                WHERE t.nombre = :nombre AND (:excluir IS NULL OR t.id <> :excluir)""", Long.class)
                .setParameter("nombre", nombre)
                .setParameter("excluir", excluirId)
                .getSingleResult() > 0;
    }
}
