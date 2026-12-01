package pe.odontocita.reporte;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import pe.odontocita.modelo.CuotaPlan;
import pe.odontocita.modelo.PlanTratamiento;
import pe.odontocita.util.Reloj;

/**
 * RF16: constancia interna del pago de una cuota (reportes/constancia_cuota.jrxml).
 * Trae el cronograma completo para que el paciente vea qué falta. No lleva datos clínicos: ni diagnóstico ni alergias.
 */
public final class ConstanciaCuotaPdf {

    private static final DateTimeFormatter EMISION = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private ConstanciaCuotaPdf() {
    }

    /** El plan con todas sus cuotas y la cuota ya pagada de la que se emite la constancia. */
    public static byte[] generar(PlanTratamiento plan, CuotaPlan cuota) {
        Map<String, Object> p = new HashMap<>();
        p.put("NUMERO", cuota.getNumeroConstancia());
        p.put("PACIENTE", plan.getPaciente().getNombreCompleto());
        p.put("DNI", plan.getPaciente().getDni());
        p.put("ODONTOLOGO", plan.getOdontologo().getNombreCompleto() + " (" + plan.getOdontologo().getCop() + ")");
        p.put("PLAN", plan.getNumeroTexto() + "   ·   total S/ " + String.format(java.util.Locale.US, "%,.2f", plan.getTotal())
                + " en " + plan.getNumeroCuotas() + (plan.getNumeroCuotas() == 1 ? " cuota" : " cuotas"));
        p.put("CUOTA", cuota.getNumero() + " de " + plan.getNumeroCuotas() + "   ·   vencía el " + cuota.getVenceTexto());
        p.put("COBRADO_EL", cuota.getPagadaEnTexto());
        p.put("MONTO", cuota.getMonto());
        p.put("SALDO", saldoDespuesDe(plan, cuota.getNumero()));
        p.put("METODO", cuota.getMetodo().getTexto());
        p.put("REFERENCIA", cuota.getReferencia());
        p.put("COBRADO_POR", cuota.getCobradoPor().getNombreVisible());
        p.put("EMITIDA", Reloj.ahora().format(EMISION));

        List<Map<String, ?>> filas = new ArrayList<>();
        for (CuotaPlan c : plan.getCuotas()) {
            Map<String, Object> fila = new HashMap<>();
            fila.put("numero", c.getNumero());
            fila.put("vence", c.getVenceTexto());
            fila.put("monto", c.getMonto());
            fila.put("esta", c.getNumero() == cuota.getNumero());
            fila.put("estado", estado(c, cuota));
            filas.add(fila);
        }
        return Reportes.pdf("constancia_cuota", p, filas);
    }

    /**
     * Lo que faltaba pagar justo después de esta cuota. Como las cuotas se cobran en orden, es el total menos
     * esta cuota y las anteriores. Así una constancia reimpresa después dice lo mismo que el día del cobro.
     */
    static BigDecimal saldoDespuesDe(PlanTratamiento plan, int numero) {
        BigDecimal pagado = BigDecimal.ZERO;
        for (CuotaPlan c : plan.getCuotas()) {
            if (c.getNumero() <= numero) {
                pagado = pagado.add(c.getMonto());
            }
        }
        return plan.getTotal().subtract(pagado);
    }

    private static String estado(CuotaPlan c, CuotaPlan esta) {
        if (c.getNumero() == esta.getNumero()) {
            return "Esta cuota";
        }
        if (c.getNumero() < esta.getNumero()) {
            return c.isPagada() ? "Pagada el " + c.getPagadaEn().format(FECHA) : "Pagada";
        }
        return "Por cobrar";
    }
}
