package pe.odontocita.negocio;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import pe.odontocita.modelo.MetodoPago;

/** Reglas del cobro (RN08) sin base de datos, para probarlas con JUnit. */
public final class ReglasCobro {

    /** Número de operación de Yape/Plin o del voucher de la tarjeta. */
    private static final Pattern REFERENCIA = Pattern.compile("[A-Za-z0-9\\-]{4,30}");
    /** Hasta 8 enteros y 2 decimales, como la columna DECIMAL(10,2). Solo dígitos: "1e3" no pasa. */
    private static final Pattern MONTO = Pattern.compile("\\d{1,8}(\\.\\d{1,2})?");

    private ReglasCobro() {
    }

    /** Campos del formulario: el medio de pago, su número de operación si lo necesita y el monto que se vio. */
    public static Map<String, String> validar(Formulario f) {
        Map<String, String> errores = new LinkedHashMap<>();
        MetodoPago metodo = metodo(f.get("metodo"));
        if (metodo == null) {
            errores.put("metodo", "Elige cómo pagó.");
        } else if (metodo.isConReferencia() && !REFERENCIA.matcher(f.get("referencia")).matches()) {
            errores.put("referencia", "Escribe el número de operación (de 4 a 30 letras, números o guiones).");
        }
        if (monto(f.get("monto")) == null) {
            errores.put("general", "Falta el monto a cobrar. Vuelve a abrir el cobro desde la lista.");
        }
        return errores;
    }

    /**
     * El monto que vio recepción ("290.00"), o null. No usa la regla del precio del catálogo (tope 99,999.99):
     * el total de una atención puede ser mayor; aquí el tope es el de la columna DECIMAL(10,2).
     */
    public static BigDecimal monto(String texto) {
        return MONTO.matcher(texto).matches() ? new BigDecimal(texto) : null;
    }

    /** "YAPE_PLIN" -> YAPE_PLIN, o null si no es un medio de pago. */
    public static MetodoPago metodo(String texto) {
        for (MetodoPago m : MetodoPago.values()) {
            if (m.name().equals(texto)) {
                return m;
            }
        }
        return null;
    }

    /** El número de operación que se guarda: solo si el medio lo lleva (en efectivo se ignora lo que se haya escrito). */
    public static String referencia(MetodoPago metodo, String texto) {
        return metodo.isConReferencia() ? texto : null;
    }

    /**
     * RN08: se cobra el importe íntegro calculado. Si el odontólogo corrigió la atención mientras recepción
     * tenía abierto el cobro, el monto que vio ya no es el total y no se cobra (prueba T09).
     */
    public static boolean montoEsElTotal(BigDecimal monto, BigDecimal total) {
        return monto != null && monto.compareTo(total) == 0;
    }
}
