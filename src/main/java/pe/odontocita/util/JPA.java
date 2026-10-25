package pe.odontocita.util;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

/**
 * Fábrica única de EntityManager para toda la aplicación.
 * Crearla es costoso (Hibernate lee y valida las entidades), por eso se crea
 * una sola vez al arrancar y se cierra al detener la aplicación.
 */
public final class JPA {

    /** volatile: se asigna en el hilo que arranca la aplicación y se lee en los hilos de las peticiones. */
    private static volatile EntityManagerFactory fabrica;

    private JPA() {
    }

    static void iniciar() {
        fabrica = Persistence.createEntityManagerFactory("odontocita");
    }

    static void cerrar() {
        if (fabrica != null && fabrica.isOpen()) {
            fabrica.close();
        }
    }

    /** Un EntityManager nuevo; quien lo pide debe cerrarlo (try-with-resources). */
    public static EntityManager em() {
        return fabrica.createEntityManager();
    }
}
