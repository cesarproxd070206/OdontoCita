package pe.odontocita.negocio;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Lo que el usuario escribió en un formulario de mantenimiento, como texto y sin espacios de más.
 * Si hay errores, el JSP vuelve a llenar los campos con ${f.v.nombre}.
 * (Pacientes tiene su propio FormularioPaciente porque tiene más reglas.)
 */
public class Formulario {

    private static final Pattern ESPACIOS = Pattern.compile("\\s+");

    private final Map<String, String> valores = new HashMap<>();

    /** Lee todos los campos enviados (request.getParameterMap()). */
    public static Formulario desde(Map<String, String[]> parametros) {
        Formulario f = new Formulario();
        for (Map.Entry<String, String[]> campo : parametros.entrySet()) {
            String[] v = campo.getValue();
            f.poner(campo.getKey(), v == null || v.length == 0 ? null : v[0]);
        }
        return f;
    }

    public Formulario poner(String campo, String valor) {
        valores.put(campo, valor == null ? "" : ESPACIOS.matcher(valor.trim()).replaceAll(" "));
        return this;
    }

    /** El valor del campo, o "" si no vino. */
    public String get(String campo) {
        return valores.getOrDefault(campo, "");
    }

    public boolean isNuevo() {
        return get("id").isEmpty();
    }

    /** Para el JSP: ${f.v.nombre}. */
    public Map<String, String> getV() {
        return valores;
    }
}
