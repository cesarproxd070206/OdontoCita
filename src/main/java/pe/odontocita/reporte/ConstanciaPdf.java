package pe.odontocita.reporte;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import pe.odontocita.modelo.Atencion;
import pe.odontocita.modelo.Cita;
import pe.odontocita.modelo.DetalleAtencion;
import pe.odontocita.modelo.Pago;
import pe.odontocita.util.Reloj;

/**
 * RF13: constancia interna de atención y cobro (reportes/constancia.jrxml).
 * No lleva datos clínicos: ni observaciones ni alergias.
 */
public final class ConstanciaPdf {

    private static final DateTimeFormatter EMISION = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private ConstanciaPdf() {
    }

    public static byte[] generar(Atencion atencion, Pago pago) {
        Cita cita = atencion.getCita();
        Map<String, Object> p = new HashMap<>();
        p.put("NUMERO", pago.getNumero());
        p.put("PACIENTE", cita.getPaciente().getNombreCompleto());
        p.put("DNI", cita.getPaciente().getDni());
        p.put("ODONTOLOGO", cita.getOdontologo().getNombreCompleto() + " (" + cita.getOdontologo().getCop() + ")");
        p.put("CITA", cita.getFechaTexto() + ", " + cita.getHorasTexto());
        p.put("COBRADO_EL", pago.getFechaHoraTexto());
        p.put("TOTAL", pago.getMonto());
        p.put("METODO", pago.getMetodo().getTexto());
        p.put("REFERENCIA", pago.getReferencia());
        p.put("COBRADO_POR", pago.getUsuario().getNombreVisible());
        p.put("EMITIDA", Reloj.ahora().format(EMISION));  // "25/10/2026 12:17", igual que "Cobrado el"

        List<Map<String, ?>> filas = new ArrayList<>();
        for (DetalleAtencion d : atencion.getDetalles()) {
            Map<String, Object> fila = new HashMap<>();
            fila.put("tratamiento", d.getTratamiento().getNombre());
            fila.put("cantidad", d.getCantidad());
            fila.put("precio", d.getPrecioUnitario());
            fila.put("subtotal", d.getSubtotal());
            filas.add(fila);
        }
        return Reportes.pdf("constancia", p, filas);
    }
}
