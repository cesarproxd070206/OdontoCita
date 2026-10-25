package pe.odontocita.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.time.LocalDateTime;
import java.util.Optional;
import pe.odontocita.modelo.Odontologo;
import pe.odontocita.modelo.Usuario;
import pe.odontocita.util.JPA;

public class UsuarioDAO {

    /** Trae el usuario con su rol en la misma consulta (JOIN FETCH). */
    public Optional<Usuario> buscarPorUsername(String username) {
        try (EntityManager em = JPA.em()) {
            return em.createQuery("SELECT u FROM Usuario u JOIN FETCH u.rol WHERE u.username = :username", Usuario.class)
                    .setParameter("username", username)
                    .getResultStream()
                    .findFirst();
        }
    }

    /** El odontólogo asociado a una cuenta, si la cuenta es de un odontólogo. */
    public Optional<Odontologo> odontologoDe(int idUsuario) {
        try (EntityManager em = JPA.em()) {
            return em.createQuery("SELECT o FROM Odontologo o WHERE o.usuario.id = :id", Odontologo.class)
                    .setParameter("id", idUsuario)
                    .getResultStream()
                    .findFirst();
        }
    }

    public void registrarAcceso(int idUsuario) {
        try (EntityManager em = JPA.em()) {
            EntityTransaction tx = em.getTransaction();
            tx.begin();
            try {
                em.find(Usuario.class, idUsuario).setUltimoAcceso(LocalDateTime.now());
                tx.commit();
            } catch (RuntimeException e) {
                tx.rollback();
                throw e;
            }
        }
    }
}
