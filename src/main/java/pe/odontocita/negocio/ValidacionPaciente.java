package pe.odontocita.negocio;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import pe.odontocita.modelo.Paciente;

/**
 * Reglas de los datos de un paciente (RF07, RNF02). No usa la base de datos, así se prueba con JUnit.
 * La base tiene las mismas reglas en CHECK: si una se escapara de aquí, SQL Server igual la rechaza.
 */
public final class ValidacionPaciente {

    private static final Pattern DNI = Pattern.compile("\\d{8}");
    /** Letras (con tildes y ñ), espacios, apóstrofo, punto y guion: "María José", "O'Brien", "Ruiz-Tagle". */
    private static final Pattern NOMBRE = Pattern.compile("[\\p{L} '.\\-]{2,80}");
    private static final Pattern CELULAR = Pattern.compile("9\\d{8}");
    private static final Pattern CORREO = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    private ValidacionPaciente() {
    }

    /** Devuelve los errores por campo; si el mapa está vacío, el formulario es válido. */
    public static Map<String, String> validar(FormularioPaciente f, LocalDate hoy) {
        Map<String, String> errores = new LinkedHashMap<>();

        if (!DNI.matcher(f.getDni()).matches()) {
            errores.put("dni", "El DNI debe tener exactamente 8 dígitos.");
        }
        if (!NOMBRE.matcher(f.getNombres()).matches()) {
            errores.put("nombres", "Escribe los nombres (solo letras, de 2 a 80 caracteres).");
        }
        if (!NOMBRE.matcher(f.getApellidos()).matches()) {
            errores.put("apellidos", "Escribe los apellidos (solo letras, de 2 a 80 caracteres).");
        }
        if (!f.getTelefono().isEmpty() && !CELULAR.matcher(f.getTelefono()).matches()) {
            errores.put("telefono", "El celular debe tener 9 dígitos y empezar en 9.");
        }
        if (!f.getCorreo().isEmpty()
                && (f.getCorreo().length() > 100 || !CORREO.matcher(f.getCorreo()).matches())) {
            errores.put("correo", "El correo no es válido.");
        }
        if (!f.getFechaNacimiento().isEmpty()) {
            try {
                LocalDate fecha = LocalDate.parse(f.getFechaNacimiento());
                if (fecha.isAfter(hoy) || fecha.isBefore(LocalDate.of(1900, 1, 1))) {
                    errores.put("fechaNacimiento", "La fecha de nacimiento no puede ser futura ni anterior a 1900.");
                }
            } catch (DateTimeParseException e) {
                errores.put("fechaNacimiento", "La fecha no es válida.");
            }
        }
        if (f.getAlergias().length() > 250) {
            errores.put("alergias", "Las alergias no pueden pasar de 250 caracteres.");
        }
        return errores;
    }

    /** Copia los datos ya validados al paciente. Los campos opcionales vacíos quedan en null. */
    public static void copiar(FormularioPaciente f, Paciente p) {
        p.setDni(f.getDni());
        p.setNombres(f.getNombres());
        p.setApellidos(f.getApellidos());
        p.setTelefono(vacioANull(f.getTelefono()));
        p.setCorreo(vacioANull(f.getCorreo()));
        p.setFechaNacimiento(f.getFechaNacimiento().isEmpty() ? null : LocalDate.parse(f.getFechaNacimiento()));
        p.setAlergias(vacioANull(f.getAlergias()));
    }

    private static String vacioANull(String texto) {
        return texto.isEmpty() ? null : texto;
    }
}
