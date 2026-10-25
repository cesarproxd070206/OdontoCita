package pe.odontocita.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * RN03: la hora que vale para la agenda es la de Lima, aunque el servidor tenga configurada otra zona.
 * Las reglas reciben "ahora" como parámetro; así las pruebas JUnit eligen la hora que quieran.
 */
public final class Reloj {

    public static final ZoneId LIMA = ZoneId.of("America/Lima");

    private static final DateTimeFormatter FECHA_LARGA =
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-PE"));

    private Reloj() {
    }

    public static LocalDateTime ahora() {
        return LocalDateTime.now(LIMA);
    }

    public static LocalDate hoy() {
        return LocalDate.now(LIMA);
    }

    /** "Lunes 26 de octubre de 2026". */
    public static String fechaLarga(LocalDate fecha) {
        String texto = fecha.format(FECHA_LARGA);
        return Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }
}
