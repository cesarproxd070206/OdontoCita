package pe.odontocita.dao;

import jakarta.persistence.EntityManager;
import pe.odontocita.modelo.Pago;

public class PagoDAO {

    private final EntityManager em;

    public PagoDAO(EntityManager em) {
        this.em = em;
    }

    public void registrar(Pago pago) {
        em.persist(pago);
    }

    /** El pago de una atención con el usuario que cobró, o null si todavía no se cobró. */
    public Pago deAtencion(int idAtencion) {
        return em.createQuery("""
                SELECT p FROM Pago p
                JOIN FETCH p.usuario
                WHERE p.atencion.id = :atencion""", Pago.class)
                .setParameter("atencion", idAtencion)
                .getResultStream()
                .findFirst()
                .orElse(null);
    }
}
