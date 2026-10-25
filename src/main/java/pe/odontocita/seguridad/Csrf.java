package pe.odontocita.seguridad;

import jakarta.servlet.http.HttpSession;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Código secreto de la sesión que llevan todos los formularios POST (campo oculto "_csrf").
 * Una página de otro sitio no lo conoce, así que no puede enviar formularios en nombre del usuario.
 */
public final class Csrf {

    public static final String ATRIBUTO = "csrf";
    public static final String PARAMETRO = "_csrf";

    private static final SecureRandom AZAR = new SecureRandom();

    private Csrf() {
    }

    /** El código de la sesión; lo crea si todavía no existe. */
    public static String de(HttpSession sesion) {
        String codigo = (String) sesion.getAttribute(ATRIBUTO);
        return codigo != null ? codigo : nuevo(sesion);
    }

    /** Cambia el código (se llama al iniciar sesión). */
    public static String nuevo(HttpSession sesion) {
        byte[] bytes = new byte[32];
        AZAR.nextBytes(bytes);
        String codigo = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sesion.setAttribute(ATRIBUTO, codigo);
        return codigo;
    }
}
