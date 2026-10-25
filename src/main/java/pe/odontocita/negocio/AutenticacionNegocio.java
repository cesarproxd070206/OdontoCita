package pe.odontocita.negocio;

import java.time.LocalDateTime;
import java.util.Optional;
import org.mindrot.jbcrypt.BCrypt;
import pe.odontocita.dao.UsuarioDAO;
import pe.odontocita.modelo.CodigoRol;
import pe.odontocita.modelo.Odontologo;
import pe.odontocita.modelo.Usuario;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Transaccion;

/** Inicio de sesión (RF01). */
public class AutenticacionNegocio {

    /** Mismo mensaje si el usuario no existe o la clave está mal: así no se revela qué usuarios existen. */
    static final String DATOS_INCORRECTOS = "Usuario o contraseña incorrectos.";

    /**
     * Hash de una clave cualquiera. Si el usuario no existe se compara igual contra este hash,
     * para que la respuesta tarde lo mismo y no delate que el usuario no existe.
     */
    private static final String HASH_FICTICIO = BCrypt.hashpw("clave-ficticia", BCrypt.gensalt(10));

    public UsuarioSesion autenticar(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new NegocioException("Escribe tu usuario y tu contraseña.");
        }

        // Una transacción: si algo falla, no se registra el acceso
        return Transaccion.resultado(em -> {
            UsuarioDAO usuarios = new UsuarioDAO(em);
            Optional<Usuario> encontrado = usuarios.buscarPorUsername(username.trim());
            String hash = encontrado.map(Usuario::getPasswordHash).orElse(HASH_FICTICIO);
            boolean claveCorrecta = BCrypt.checkpw(password, hash);

            if (encontrado.isEmpty() || !claveCorrecta) {
                throw new NegocioException(DATOS_INCORRECTOS);
            }
            Usuario usuario = encontrado.get();
            if (!usuario.isActivo()) {
                throw new NegocioException("Tu cuenta está desactivada. Consulta con el administrador.");
            }

            CodigoRol rol = usuario.getRol().getCodigo();
            String nombre = usuario.getUsername();
            Integer idOdontologo = null;

            if (rol == CodigoRol.ODONTOLOGO) {
                Odontologo odontologo = usuarios.odontologoDe(usuario.getId())
                        .orElseThrow(() -> new NegocioException("Tu cuenta no está asociada a ningún odontólogo."));
                if (!odontologo.isActivo()) {
                    throw new NegocioException("Tu cuenta está desactivada. Consulta con el administrador.");
                }
                idOdontologo = odontologo.getId();
                nombre = odontologo.getNombreCompleto();
            }

            usuario.setUltimoAcceso(LocalDateTime.now());
            return new UsuarioSesion(usuario.getId(), usuario.getUsername(), nombre, rol, idOdontologo);
        });
    }
}
