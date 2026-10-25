package pe.odontocita.negocio;

import java.util.Map;
import java.util.regex.Pattern;
import pe.odontocita.modelo.Paciente;

/**
 * Lo que el usuario escribió en el formulario de paciente, tal cual (como texto).
 * Sirve para validar y, si hay errores, para volver a llenar el formulario sin perder lo escrito.
 */
public class FormularioPaciente {

    private static final Pattern ESPACIOS = Pattern.compile("\\s+");

    private String id = "";
    private String dni = "";
    private String nombres = "";
    private String apellidos = "";
    private String telefono = "";
    private String correo = "";
    private String fechaNacimiento = "";
    private String alergias = "";

    /**
     * Lee los campos del formulario enviado (request.getParameterMap()), sin espacios de más.
     * Recibe un Map y no el request, para que la capa de negocio no dependa de los Servlets.
     */
    public static FormularioPaciente desde(Map<String, String[]> parametros) {
        FormularioPaciente f = new FormularioPaciente();
        f.id = leer(parametros, "id");
        f.dni = leer(parametros, "dni");
        f.nombres = leer(parametros, "nombres");
        f.apellidos = leer(parametros, "apellidos");
        f.telefono = leer(parametros, "telefono");
        f.correo = leer(parametros, "correo").toLowerCase();
        f.fechaNacimiento = leer(parametros, "fechaNacimiento");
        f.alergias = leer(parametros, "alergias");
        return f;
    }

    private static String leer(Map<String, String[]> parametros, String nombre) {
        String[] valores = parametros.get(nombre);
        return limpiar(valores == null || valores.length == 0 ? null : valores[0]);
    }

    /** Llena el formulario con un paciente que ya existe (para editarlo). */
    public static FormularioPaciente de(Paciente p) {
        FormularioPaciente f = new FormularioPaciente();
        f.id = String.valueOf(p.getId());
        f.dni = p.getDni();
        f.nombres = p.getNombres();
        f.apellidos = p.getApellidos();
        f.telefono = p.getTelefono() == null ? "" : p.getTelefono();
        f.correo = p.getCorreo() == null ? "" : p.getCorreo();
        f.fechaNacimiento = p.getFechaNacimiento() == null ? "" : p.getFechaNacimiento().toString();
        f.alergias = p.getAlergias() == null ? "" : p.getAlergias();
        return f;
    }

    /** Quita espacios al inicio y al final, y deja uno solo entre palabras. */
    static String limpiar(String texto) {
        return texto == null ? "" : ESPACIOS.matcher(texto.trim()).replaceAll(" ");
    }

    public boolean isNuevo() {
        return id.isEmpty();
    }

    public String getId() {
        return id;
    }

    public String getDni() {
        return dni;
    }

    public String getNombres() {
        return nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public String getTelefono() {
        return telefono;
    }

    public String getCorreo() {
        return correo;
    }

    public String getFechaNacimiento() {
        return fechaNacimiento;
    }

    public String getAlergias() {
        return alergias;
    }
}
