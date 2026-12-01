package pe.odontocita.negocio;

import static pe.odontocita.negocio.EspecialidadNegocio.exigirAdmin;

import jakarta.persistence.PersistenceException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.mindrot.jbcrypt.BCrypt;
import pe.odontocita.dao.UsuarioDAO;
import pe.odontocita.modelo.CodigoRol;
import pe.odontocita.modelo.Odontologo;
import pe.odontocita.modelo.Rol;
import pe.odontocita.modelo.Usuario;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Transaccion;

/**
 * RF03: cuentas de usuario y roles. Solo el administrador.
 * Las cuentas de odontólogos se crean desde Odontólogos (van junto con su ficha).
 */
public class UsuarioNegocio {

    public List<Usuario> listar(UsuarioSesion usuario) {
        exigirAdmin(usuario);
        return Transaccion.resultado(em -> new UsuarioDAO(em).listar());
    }

    /** Los tres roles del sistema. Son fijos (el código depende de ellos): solo se listan, no se editan. */
    public List<Rol> roles(UsuarioSesion usuario) {
        exigirAdmin(usuario);
        return Transaccion.resultado(em -> new UsuarioDAO(em).roles());
    }

    /** Nombre del odontólogo de cada cuenta de odontólogo, para mostrarlo en la lista (id de usuario -> nombre). */
    public Map<Integer, String> nombresDeOdontologos(UsuarioSesion usuario) {
        exigirAdmin(usuario);
        Map<Integer, String> nombres = new HashMap<>();
        for (Odontologo o : Transaccion.resultado(em -> new UsuarioDAO(em).odontologos())) {
            nombres.put(o.getUsuario().getId(), o.getNombreCompleto());
        }
        return nombres;
    }

    public Usuario obtener(int id, UsuarioSesion usuario) {
        exigirAdmin(usuario);
        Usuario u = Transaccion.resultado(em -> new UsuarioDAO(em).buscarPorId(id));
        if (u == null) {
            throw new NegocioException("El usuario no existe.");
        }
        return u;
    }

    public int crear(Formulario f, UsuarioSesion usuario) {
        exigirAdmin(usuario);
        Map<String, String> errores = ValidacionAdmin.usuario(f);
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
        String username = f.get("username").toLowerCase();
        try {
            return Transaccion.resultado(em -> {
                UsuarioDAO dao = new UsuarioDAO(em);
                if (dao.existeUsername(username)) {
                    throw new ValidacionException(Map.of("username", "Ese usuario ya existe."));
                }
                Usuario nuevo = new Usuario();
                nuevo.setUsername(username);
                nuevo.setNombreCompleto(f.get("nombreCompleto"));
                nuevo.setPasswordHash(BCrypt.hashpw(f.get("clave"), BCrypt.gensalt(10)));
                nuevo.setRol(dao.rol(CodigoRol.valueOf(f.get("rol"))));
                dao.registrar(nuevo);
                return nuevo.getId();
            });
        } catch (PersistenceException ex) {
            if (Transaccion.violaRestriccion(ex, "uq_usuario_username")) {
                throw new ValidacionException(Map.of("username", "Ese usuario ya existe."));
            }
            throw ex;
        }
    }

    /** Corrige el nombre de la persona. El de un odontólogo no va aquí: se cambia en su ficha. */
    public void cambiarNombre(int id, Formulario f, UsuarioSesion usuario) {
        exigirAdmin(usuario);
        Map<String, String> errores = ValidacionAdmin.nombreCompleto(f);
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
        Transaccion.ejecutar(em -> {
            Usuario u = new UsuarioDAO(em).buscarPorId(id);
            if (u == null) {
                throw new NegocioException("El usuario no existe.");
            }
            if (u.getRol().getCodigo() == CodigoRol.ODONTOLOGO) {
                throw new NegocioException("El nombre de un odontólogo se cambia en Odontólogos.");
            }
            u.setNombreCompleto(f.get("nombreCompleto"));
        });
    }

    /** Nadie se desactiva a sí mismo, y siempre queda al menos un administrador activo. */
    public void cambiarEstado(int id, boolean activo, UsuarioSesion usuario) {
        exigirAdmin(usuario);
        if (!activo && id == usuario.getIdUsuario()) {
            throw new NegocioException("No puedes desactivar tu propia cuenta.");
        }
        Transaccion.ejecutar(em -> {
            UsuarioDAO dao = new UsuarioDAO(em);
            Usuario u = dao.buscarPorId(id);
            if (u == null) {
                throw new NegocioException("El usuario no existe.");
            }
            if (!activo && u.isActivo() && u.getRol().getCodigo() == CodigoRol.ADMIN && dao.adminsActivos() <= 1) {
                throw new NegocioException("Debe quedar al menos un administrador activo.");
            }
            u.setActivo(activo);
            if (activo) {
                u.desbloquear();  // al reactivarla, empieza sin fallos pendientes
            }
        });
    }

    /** El administrador escribe una contraseña nueva para la cuenta (por ejemplo, si el usuario la olvidó). */
    public void restablecerClave(int id, Formulario f, UsuarioSesion usuario) {
        exigirAdmin(usuario);
        Map<String, String> errores = ValidacionAdmin.clave(f);
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
        Transaccion.ejecutar(em -> {
            Usuario u = new UsuarioDAO(em).buscarPorId(id);
            if (u == null) {
                throw new NegocioException("El usuario no existe.");
            }
            u.setPasswordHash(BCrypt.hashpw(f.get("clave"), BCrypt.gensalt(10)));
            u.desbloquear();  // con la clave nueva ya puede entrar, aunque estuviera bloqueada
        });
    }
}
