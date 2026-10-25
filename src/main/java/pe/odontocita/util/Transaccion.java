package pe.odontocita.util;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Plantilla de transacción: abre el EntityManager, inicia la transacción, ejecuta el trabajo y confirma.
 * Si el trabajo lanza cualquier error, deshace todo (rollback) y deja pasar el error.
 *
 * Uso:  Transaccion.ejecutar(em -> new EspecialidadDAO(em).registrar(e));
 */
public final class Transaccion {

    private Transaccion() {
    }

    /** Para operaciones que no devuelven nada. */
    public static void ejecutar(Consumer<EntityManager> trabajo) {
        resultado(em -> {
            trabajo.accept(em);
            return null;
        });
    }

    /** Para operaciones que devuelven algo (por ejemplo, el id de lo que se creó). */
    public static <T> T resultado(Function<EntityManager, T> trabajo) {
        try (EntityManager em = JPA.em()) {
            EntityTransaction tx = em.getTransaction();
            try {
                tx.begin();
                T valor = trabajo.apply(em);
                tx.commit();
                return valor;
            } catch (RuntimeException e) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw e;
            }
        }
    }

    /** ¿El error de la base vino de esa restricción (UNIQUE, CHECK...)? Se busca su nombre en la cadena de causas. */
    public static boolean violaRestriccion(Throwable error, String restriccion) {
        for (Throwable e = error; e != null; e = e.getCause()) {
            if (e.getMessage() != null && e.getMessage().contains(restriccion)) {
                return true;
            }
        }
        return false;
    }
}
