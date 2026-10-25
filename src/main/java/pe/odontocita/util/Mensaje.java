package pe.odontocita.util;

import jakarta.servlet.http.HttpSession;
import java.io.Serializable;

/**
 * Mensaje que se muestra una sola vez en la página siguiente ("Paciente guardado").
 * Se usa con el patrón PRG: después de un POST se redirige, y el mensaje viaja en la sesión.
 * Lo muestra y lo borra cabecera.jspf.
 */
public class Mensaje implements Serializable {

    private static final long serialVersionUID = 1L;
    public static final String ATRIBUTO = "mensaje";

    private final String tipo;   // clase de alerta de Bootstrap: success, danger, warning
    private final String texto;

    private Mensaje(String tipo, String texto) {
        this.tipo = tipo;
        this.texto = texto;
    }

    public static void exito(HttpSession sesion, String texto) {
        sesion.setAttribute(ATRIBUTO, new Mensaje("success", texto));
    }

    public static void error(HttpSession sesion, String texto) {
        sesion.setAttribute(ATRIBUTO, new Mensaje("danger", texto));
    }

    public String getTipo() {
        return tipo;
    }

    public String getTexto() {
        return texto;
    }
}
