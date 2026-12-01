package pe.odontocita.negocio;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Reglas de los formularios de administración (RF03–RF06). No usa la base de datos.
 * Las reglas que comparan con otras filas (nombre repetido, horario que se cruza) van en cada *Negocio.
 */
public final class ValidacionAdmin {

    /** Nombres de catálogo: letras, números y signos comunes ("Resina (2 caras)", "Endodoncia - molar"). */
    private static final Pattern NOMBRE_CATALOGO = Pattern.compile("[\\p{L}\\p{N} '.,()/+\\-]+");
    private static final Pattern NOMBRE_PERSONA = Pattern.compile("[\\p{L} '.\\-]{2,80}");
    private static final Pattern NOMBRE_COMPLETO = Pattern.compile("[\\p{L} '.\\-]{3,120}");
    private static final Pattern COP = Pattern.compile("COP-\\d{4,6}");
    private static final Pattern USUARIO = Pattern.compile("[a-z0-9._\\-]{4,60}");
    private static final Pattern UNA_LETRA = Pattern.compile(".*\\p{L}.*");
    private static final Pattern UN_DIGITO = Pattern.compile(".*\\d.*");
    private static final Pattern NUMERO = Pattern.compile("\\d{1,9}");
    private static final Pattern DIA = Pattern.compile("[1-7]");
    private static final Pattern PRECIO =Pattern.compile("\\d{1,5}([.,]\\d{1,2})?");
    private static final BigDecimal PRECIO_MAXIMO = new BigDecimal("99999.99");

    /** Horario de atención posible del consultorio. */
    public static final LocalTime APERTURA = LocalTime.of(6, 0);
    public static final LocalTime CIERRE = LocalTime.of(22, 0);

    private ValidacionAdmin() {
    }

    public static Map<String, String> especialidad(Formulario f) {
        Map<String, String> errores = new LinkedHashMap<>();
        nombreCatalogo(f.get("nombre"), 100, errores);
        return errores;
    }

    public static Map<String, String> tratamiento(Formulario f) {
        Map<String, String> errores = new LinkedHashMap<>();
        nombreCatalogo(f.get("nombre"), 100, errores);
        if (f.get("descripcion").length() > 250) {
            errores.put("descripcion", "La descripción no puede pasar de 250 caracteres.");
        }
        if (precio(f.get("precio")) == null) {
            errores.put("precio", "Escribe un precio entre 0 y 99,999.99, con hasta 2 decimales.");
        }
        return errores;
    }

    /** El precio en soles, o null si no es válido. Acepta "80", "80.5" y "80,50". */
    public static BigDecimal precio(String texto) {
        // Solo dígitos y hasta 2 decimales: BigDecimal por sí solo aceptaría "1e3" como 1000
        if (!PRECIO.matcher(texto).matches()) {
            return null;
        }
        BigDecimal precio = new BigDecimal(texto.replace(',', '.'));
        return precio.compareTo(PRECIO_MAXIMO) > 0 ? null : precio.setScale(2);
    }

    /** Datos del odontólogo. Si es nuevo también se valida la cuenta con la que entrará. */
    public static Map<String, String> odontologo(Formulario f) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (!NOMBRE_PERSONA.matcher(f.get("nombres")).matches()) {
            errores.put("nombres", "Escribe los nombres (solo letras, de 2 a 80 caracteres).");
        }
        if (!NOMBRE_PERSONA.matcher(f.get("apellidos")).matches()) {
            errores.put("apellidos", "Escribe los apellidos (solo letras, de 2 a 80 caracteres).");
        }
        if (!COP.matcher(cop(f.get("cop"))).matches()) {
            errores.put("cop", "La colegiatura debe tener la forma COP-12345 (de 4 a 6 dígitos).");
        }
        if (!NUMERO.matcher(f.get("especialidad")).matches()) {
            errores.put("especialidad", "Elige la especialidad.");
        }
        if (f.isNuevo()) {
            cuenta(f, errores);
        }
        return errores;
    }

    /** "cop 21458", "21458" o "COP-21458" se guardan igual: COP-21458. */
    public static String cop(String texto) {
        String digitos = texto.toUpperCase().replace("COP", "").replaceAll("[^0-9]", "");
        return digitos.isEmpty() ? texto.toUpperCase() : "COP-" + digitos;
    }

    /** Usuario nuevo (administrador o recepción). */
    public static Map<String, String> usuario(Formulario f) {
        Map<String, String> errores = new LinkedHashMap<>();
        nombreCompleto(f, errores);
        if (!"ADMIN".equals(f.get("rol")) && !"RECEPCION".equals(f.get("rol"))) {
            errores.put("rol", "Elige el rol. Las cuentas de odontólogos se crean desde Odontólogos.");
        }
        cuenta(f, errores);
        return errores;
    }

    /** Nombre de la persona que usa una cuenta de administrador o de recepción (al corregirlo). */
    public static Map<String, String> nombreCompleto(Formulario f) {
        Map<String, String> errores = new LinkedHashMap<>();
        nombreCompleto(f, errores);
        return errores;
    }

    private static void nombreCompleto(Formulario f, Map<String, String> errores) {
        if (!NOMBRE_COMPLETO.matcher(f.get("nombreCompleto")).matches()) {
            errores.put("nombreCompleto", "Escribe el nombre y los apellidos de la persona (solo letras, de 3 a 120 caracteres).");
        }
    }

    /** Usuario y contraseña de una cuenta nueva. */
    private static void cuenta(Formulario f, Map<String, String> errores) {
        if (!USUARIO.matcher(f.get("username").toLowerCase()).matches()) {
            errores.put("username", "El usuario debe tener de 4 a 60 caracteres: letras minúsculas, números, punto, guion o guion bajo.");
        }
        clave(f, errores);
    }

    /** Contraseña nueva y su confirmación (también al restablecerla). */
    public static Map<String, String> clave(Formulario f) {
        Map<String, String> errores = new LinkedHashMap<>();
        clave(f, errores);
        return errores;
    }

    private static void clave(Formulario f, Map<String, String> errores) {
        String clave = f.get("clave");
        // 72: BCrypt ignora lo que pasa de 72 bytes
        if (clave.length() < 8 || clave.length() > 72 || !UNA_LETRA.matcher(clave).matches() || !UN_DIGITO.matcher(clave).matches()) {
            errores.put("clave", "La contraseña debe tener de 8 a 72 caracteres, con al menos una letra y un número.");
        } else if (!clave.equals(f.get("confirmar"))) {
            errores.put("confirmar", "Las dos contraseñas no coinciden.");
        }
    }

    /** Un intervalo de horario: día 1–7, horas válidas dentro de 06:00–22:00 y de al menos 30 minutos. */
    public static Map<String, String> horario(Formulario f) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (!DIA.matcher(f.get("dia")).matches()) {
            errores.put("dia", "Elige el día.");
        }
        LocalTime inicio = hora(f.get("inicio"));
        LocalTime fin = hora(f.get("fin"));
        if (inicio == null) {
            errores.put("inicio", "Escribe la hora de inicio.");
        }
        if (fin == null) {
            errores.put("fin", "Escribe la hora de fin.");
        }
        if (inicio != null && fin != null) {
            if (inicio.isBefore(APERTURA) || fin.isAfter(CIERRE)) {
                errores.put("inicio", "El horario debe estar entre las 06:00 y las 22:00.");
            } else if (!fin.isAfter(inicio.plusMinutes(29))) {
                errores.put("fin", "El fin debe ser al menos 30 minutos después del inicio.");
            }
        }
        return errores;
    }

    /** "08:00" -> 08:00, o null si no es una hora. */
    public static LocalTime hora(String texto) {
        try {
            return LocalTime.parse(texto);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Dos intervalos se cruzan si uno empieza antes de que termine el otro. Los contiguos (08–10 y 10–12) no se cruzan. */
    public static boolean seCruzan(LocalTime inicio1, LocalTime fin1, LocalTime inicio2, LocalTime fin2) {
        return inicio1.isBefore(fin2) && inicio2.isBefore(fin1);
    }

    private static void nombreCatalogo(String nombre, int maximo, Map<String, String> errores) {
        if (nombre.length() < 2 || nombre.length() > maximo || !NOMBRE_CATALOGO.matcher(nombre).matches()) {
            errores.put("nombre", "Escribe un nombre de 2 a " + maximo + " caracteres (letras, números y signos comunes).");
        }
    }
}
