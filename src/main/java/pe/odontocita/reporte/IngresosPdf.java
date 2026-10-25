package pe.odontocita.reporte;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import pe.odontocita.dao.ReporteDAO.CobroPorMetodo;
import pe.odontocita.dao.ReporteDAO.IngresoTratamiento;
import pe.odontocita.modelo.MetodoPago;
import pe.odontocita.util.Reloj;

/** RF15: ingresos del mes por tratamiento y por medio de pago (reportes/ingresos.jrxml). */
public final class IngresosPdf {

    private static final DateTimeFormatter MES = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale.forLanguageTag("es-PE"));
    private static final DateTimeFormatter EMISION = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private IngresosPdf() {
    }

    public static byte[] generar(YearMonth mes, List<IngresoTratamiento> tratamientos, List<CobroPorMetodo> metodos) {
        BigDecimal total = BigDecimal.ZERO;
        int cobros = 0;
        Map<String, Object> p = new HashMap<>();
        for (MetodoPago m : MetodoPago.values()) {  // los tres medios, aunque alguno no tenga cobros
            p.put(m.name() + "_N", 0);
            p.put(m.name(), BigDecimal.ZERO);
        }
        for (CobroPorMetodo c : metodos) {
            p.put(c.metodo().name() + "_N", c.cobros().intValue());
            p.put(c.metodo().name(), c.monto());
            total = total.add(c.monto());
            cobros += c.cobros().intValue();
        }
        String nombreMes = mes.format(MES);
        p.put("MES", Character.toUpperCase(nombreMes.charAt(0)) + nombreMes.substring(1));
        p.put("COBROS", cobros);
        p.put("TOTAL", total);
        p.put("EMITIDO", Reloj.ahora().format(EMISION));

        List<Map<String, ?>> filas = new ArrayList<>();
        for (IngresoTratamiento t : tratamientos) {
            Map<String, Object> fila = new HashMap<>();
            fila.put("tratamiento", t.tratamiento());
            fila.put("cantidad", t.cantidad().intValue());
            fila.put("monto", t.monto());
            fila.put("porcentaje", porcentaje(t.monto(), total));
            filas.add(fila);
        }
        return Reportes.pdf("ingresos", p, filas);
    }

    /** Qué parte del total es este monto, con un decimal (12.5). */
    static BigDecimal porcentaje(BigDecimal monto, BigDecimal total) {
        if (total.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return monto.multiply(BigDecimal.valueOf(100)).divide(total, 1, RoundingMode.HALF_UP);
    }
}
