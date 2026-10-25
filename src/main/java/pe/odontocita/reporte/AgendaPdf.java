package pe.odontocita.reporte;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import pe.odontocita.modelo.Cita;
import pe.odontocita.util.Reloj;

/** RF14: agenda de un día, agrupada por odontólogo (reportes/agenda.jrxml). Sin datos clínicos. */
public final class AgendaPdf {

    private static final DateTimeFormatter EMISION = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private AgendaPdf() {
    }

    /** filtro: "Todos los odontólogos" o el nombre del odontólogo elegido. */
    public static byte[] generar(LocalDate fecha, List<Cita> citas, String filtro) {
        // El reporte agrupa por odontólogo: las filas deben venir juntas por odontólogo y, dentro, por hora
        List<Cita> ordenadas = new ArrayList<>(citas);
        ordenadas.sort(Comparator.comparing((Cita c) -> c.getOdontologo().getApellidos())
                .thenComparing(c -> c.getOdontologo().getNombres())
                .thenComparing(Cita::getHoraInicio));

        Map<String, Object> p = new HashMap<>();
        p.put("FECHA", Reloj.fechaLarga(fecha));
        p.put("FILTRO", filtro);
        p.put("CITAS", citas.size());
        p.put("PROGRAMADAS", (int) citas.stream().filter(Cita::isProgramada).count());
        p.put("EMITIDO", Reloj.ahora().format(EMISION));

        List<Map<String, ?>> filas = new ArrayList<>();
        for (Cita c : ordenadas) {
            Map<String, Object> fila = new HashMap<>();
            fila.put("odontologo", c.getOdontologo().getNombreCompleto());
            fila.put("hora", c.getHorasTexto());
            fila.put("paciente", c.getPaciente().getNombreCompleto());
            fila.put("dni", c.getPaciente().getDni());
            fila.put("motivo", c.getMotivo() == null ? "" : c.getMotivo());
            fila.put("estado", c.getEstado().getTexto());
            filas.add(fila);
        }
        return Reportes.pdf("agenda", p, filas);
    }
}
