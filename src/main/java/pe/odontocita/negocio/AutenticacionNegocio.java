package pe.odontocita.negocio;

import java.time.LocalDateTime;
import java.util.Optional;
import org.mindrot.jbcrypt.BCrypt;
import pe.odontocita.dao.UsuarioDAO;
import pe.odontocita.modelo.CodigoRol;
import pe.odontocita.modelo.Odontologo;
import pe.odontocita.modelo.Usuario;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Reloj;
import pe.odontocita.util.Transaccion;

/** Inicio de sesión (RF01), con bloqueo tras varias contraseñas equivocadas seguidas. */
public class AutenticacionNegocio {

    /** Comprueba el estado actual, porque la sesión conserva los datos del día del login. */
    public boolean sesionVigente(UsuarioSesion sesion) {
        return Transaccion.resultado(em -> {
            UsuarioDAO dao = new UsuarioDAO(em);
            Usuario cuenta = dao.buscarPorId(sesion.getIdUsuario());
            if (!cuentaHabilitada(cuenta, sesion.getRol())) {
                return false;
            }
            if (sesion.isOdontologo()) {
                Odontologo odontologo = dao.odontologoDe(cuenta.getId()).orElse(null);
                return odontologo != null && odontologo.isActivo()
                        && odontologo.getId().equals(sesion.getIdOdontologo());
            }
            return true;
        });
    }

    static boolean cuentaHabilitada(Usuario cuenta, CodigoRol rolSesion) {
        return cuenta != null && cuenta.isActivo() && cuenta.getRol().getCodigo() == rolSesion;
    }

    /** Mismo mensaje si el usuario no existe o la clave está mal: así no se revela qué usuarios existen. */
    static final String DATOS_INCORRECTOS = "Usuario o contraseña incorrectos.";

    static final String BLOQUEADA = "La cuenta está bloqueada " + Usuario.MINUTOS_BLOQUEO
            + " minutos por varias contraseñas equivocadas. Vuelve a intentarlo más tarde o pide al administrador que restablezca tu contraseña.";

    /**
     * Hash de una clave cualquiera. Si el usuario no existe se compara igual contra este hash,
     * para que la respuesta tarde lo mismo y no delate que el usuario no existe.
     */
    private static final String HASH_FICTICIO = BCrypt.hashpw("clave-ficticia", BCrypt.gensalt(10));

    /** Lo que resultó del intento: la sesión si entró, o el mensaje de error. */
    private record Intento(UsuarioSesion sesion, String error) {
    }

    public UsuarioSesion autenticar(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new NegocioException("Escribe tu usuario y tu contraseña.");
        }
        LocalDateTime ahora = Reloj.ahora();
        // El error se avisa DESPUÉS de confirmar la transacción: si se lanzara adentro, se desharía
        // también el contador de intentos fallidos y el bloqueo nunca llegaría.
        Intento intento = Transaccion.resultado(em -> {
            UsuarioDAO usuarios = new UsuarioDAO(em);
            Optional<Usuario> encontrado = usuarios.buscarParaLogin(username.trim());
            String hash = encontrado.map(Usuario::getPasswordHash).orElse(HASH_FICTICIO);
            boolean claveCorrecta = BCrypt.checkpw(password, hash);

            if (encontrado.isEmpty()) {
                return new Intento(null, DATOS_INCORRECTOS);
            }
            Usuario usuario = encontrado.get();
            // Bloqueada: no entra ni con la contraseña correcta, y mientras tanto no se cuentan más fallos
            if (usuario.estaBloqueado(ahora)) {
                return new Intento(null, BLOQUEADA);
            }
            if (!claveCorrecta) {
                usuario.registrarFallo(ahora);
                return new Intento(null, usuario.estaBloqueado(ahora) ? BLOQUEADA : DATOS_INCORRECTOS);
            }
            if (!usuario.isActivo()) {
                return new Intento(null, "Tu cuenta está desactivada. Consulta con el administrador.");
            }

            CodigoRol rol = usuario.getRol().getCodigo();
            String nombre = usuario.getNombreVisible();
            Integer idOdontologo = null;
            if (rol == CodigoRol.ODONTOLOGO) {
                Optional<Odontologo> odontologo = usuarios.odontologoDe(usuario.getId());
                if (odontologo.isEmpty() || !odontologo.get().isActivo()) {
                    return new Intento(null, "Tu cuenta está desactivada. Consulta con el administrador.");
                }
                idOdontologo = odontologo.get().getId();
                nombre = odontologo.get().getNombreCompleto();
            }
            usuario.registrarAcceso(ahora);
            return new Intento(new UsuarioSesion(usuario.getId(), usuario.getUsername(), nombre, rol, idOdontologo), null);
        });
        if (intento.error() != null) {
            throw new NegocioException(intento.error());
        }
        return intento.sesion();
    }
}
