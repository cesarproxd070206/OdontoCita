package pe.odontocita.reporte;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collection;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRParameter;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;

/**
 * Genera los PDF con JasperReports. Los diseños están en src/main/resources/reportes/*.jrxml
 * (se pueden abrir en Jaspersoft Studio). Cada uno se compila la primera vez que se usa y queda en memoria.
 */
public final class Reportes {

    private static final Locale PERU = Locale.forLanguageTag("es-PE");
    private static final Map<String, JasperReport> COMPILADOS = new ConcurrentHashMap<>();

    private Reportes() {
    }

    /**
     * Llena el reporte con los parámetros (datos de la cabecera) y las filas (el detalle) y lo exporta a PDF.
     * Cada fila es un Map: sus claves son los nombres de los $F{campos} del .jrxml.
     */
    public static byte[] pdf(String nombre, Map<String, Object> parametros, Collection<Map<String, ?>> filas) {
        JasperReport reporte = COMPILADOS.computeIfAbsent(nombre, Reportes::compilar);
        Map<String, Object> todos = new HashMap<>(parametros);
        todos.put(JRParameter.REPORT_LOCALE, PERU);  // números como 1,234.50 y fechas en español
        try {
            JasperPrint lleno = JasperFillManager.fillReport(reporte, todos, new JRMapCollectionDataSource(filas));
            return JasperExportManager.exportReportToPdf(lleno);
        } catch (JRException e) {
            throw new ReporteException("No se pudo generar el reporte " + nombre, e);
        }
    }

    private static JasperReport compilar(String nombre) {
        try (InputStream diseno = Reportes.class.getResourceAsStream("/reportes/" + nombre + ".jrxml")) {
            if (diseno == null) {
                throw new ReporteException("No existe el diseño /reportes/" + nombre + ".jrxml", null);
            }
            return JasperCompileManager.compileReport(diseno);
        } catch (IOException | JRException e) {
            throw new ReporteException("No se pudo compilar el reporte " + nombre, e);
        }
    }
}
