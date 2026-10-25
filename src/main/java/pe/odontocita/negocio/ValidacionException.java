package pe.odontocita.negocio;

import java.util.Map;

/** Uno o más campos de un formulario no son válidos. Cada error va junto a su campo. */
public class ValidacionException extends NegocioException {

    private final Map<String, String> errores;

    public ValidacionException(Map<String, String> errores) {
        super("Revisa los datos marcados.");
        this.errores = errores;
    }

    public Map<String, String> getErrores() {
        return errores;
    }
}
