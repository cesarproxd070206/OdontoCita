package pe.odontocita.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import pe.odontocita.modelo.CodigoRol;
import pe.odontocita.modelo.Odontologo;
import pe.odontocita.modelo.Rol;
import pe.odontocita.modelo.Usuario;

public class UsuarioDAO {

    private final EntityManager em;

    public UsuarioDAO(EntityManager em) {
        this.em = em;
    }

    /**
     * Para el login: el usuario con su fila bloqueada hasta el fin de la transacción.
     * Si llegan dos intentos a la vez, el segundo espera: ningún fallo se pierde al contarlos.
     * Sin JOIN FETCH a propósito: así se bloquea solo la fila del usuario y no la de su rol
     * (si no, los logins de todos los usuarios de ese rol se esperarían entre sí).
     */
    public Optional<Usuario> buscarParaLogin(String username) {
        return em.createQuery("SELECT u FROM Usuario u WHERE u.username = :username", Usuario.class)
                .setParameter("username", username)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultStream()
                .findFirst();
    }

    public Usuario buscarPorId(int id) {
        return em.createQuery("SELECT u FROM Usuario u JOIN FETCH u.rol WHERE u.id = :id", Usuario.class)
                .setParameter("id", id)
                .getResultStream()
                .findFirst()
                .orElse(null);
    }

    public List<Usuario> listar() {
        return em.createQuery("SELECT u FROM Usuario u JOIN FETCH u.rol ORDER BY u.rol.codigo, u.username", Usuario.class)
                .getResultList();
    }

    public void registrar(Usuario usuario) {
        em.persist(usuario);
    }

    /** El odontólogo asociado a una cuenta, si la cuenta es de un odontólogo. */
    public Optional<Odontologo> odontologoDe(int idUsuario) {
        return em.createQuery("SELECT o FROM Odontologo o WHERE o.usuario.id = :id", Odontologo.class)
                .setParameter("id", idUsuario)
                .getResultStream()
                .findFirst();
    }

    /** Todas las fichas de odontólogos (para mostrar su nombre junto a la cuenta). */
    public List<Odontologo> odontologos() {
        return em.createQuery("SELECT o FROM Odontologo o JOIN FETCH o.usuario", Odontologo.class).getResultList();
    }

    public boolean existeUsername(String username) {
        return em.createQuery("SELECT COUNT(u) FROM Usuario u WHERE u.username = :username", Long.class)
                .setParameter("username", username)
                .getSingleResult() > 0;
    }

    public List<Rol> roles() {
        return em.createQuery("SELECT r FROM Rol r ORDER BY r.id", Rol.class).getResultList();
    }

    public Rol rol(CodigoRol codigo) {
        return em.createQuery("SELECT r FROM Rol r WHERE r.codigo = :codigo", Rol.class)
                .setParameter("codigo", codigo)
                .getSingleResult();
    }

    /**
     * Administradores activos, con sus filas bloqueadas hasta el fin de la transacción.
     * Si dos administradores se desactivan entre sí a la vez, el segundo espera y vuelve a contar.
     */
    public long adminsActivos() {
        return em.createQuery("""
                SELECT u FROM Usuario u
                WHERE u.rol.codigo = :admin AND u.activo = true""", Usuario.class)
                .setParameter("admin", CodigoRol.ADMIN)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList()
                .size();
    }
}
