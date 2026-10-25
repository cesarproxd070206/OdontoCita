package pe.odontocita.negocio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import pe.odontocita.modelo.Cita;
import pe.odontocita.modelo.HorarioOdontologo;

/**
 * Reglas de la agenda (RN01–RN03) sin base de datos, para probarlas con JUnit.
 * CitaNegocio les pasa lo que leyó de la base dentro de la transacción y la hora de Lima.
 */
public final class ReglasCita {

    /** Duraciones que se pueden elegir, en minutos. */
    public static final List<Integer> DURACIONES = List.of(15, 30, 45, 60, 90, 120);
    /** Hasta cuántos días adelante se agenda. */
    public static final int DIAS_ADELANTE = 180;

    private static final Pattern DNI = Pattern.compile("\\d{8}");
    private static final Pattern NUMERO = Pattern.compile("\\d{1,9}");

    private ReglasCita() {
    }

    /**
     * Campos del formulario de cita. En una cita nueva también el paciente (DNI) y el odontólogo;
     * al reprogramar (el formulario trae id) esos dos no cambian y no se revisan.
     */
    public static Map<String, String> validar(Formulario f, LocalDateTime ahora) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (f.isNuevo()) {
            if (!DNI.matcher(f.get("dni")).matches()) {
                errores.put("dni", "Escribe el DNI del paciente (8 dígitos).");
            }
            if (!NUMERO.matcher(f.get("odontologo")).matches()) {
                errores.put("odontologo", "Elige el odontólogo.");
            }
        }
        LocalDate fecha = fecha(f.get("fecha"));
        LocalTime inicio = inicio(f.get("inicio"));
        Integer duracion = duracion(f.get("duracion"));
        if (fecha == null) {
            errores.put("fecha", "Elige la fecha.");
        } else if (fecha.isAfter(ahora.toLocalDate().plusDays(DIAS_ADELANTE))) {
            errores.put("fecha", "Solo se agenda hasta " + DIAS_ADELANTE + " días adelante.");
        }
        if (inicio == null) {
            errores.put("inicio", "Escribe la hora de inicio en cuartos de hora (08:00, 08:15, 08:30…).");
        }
        if (duracion == null) {
            errores.put("duracion", "Elige la duración.");
        }
        if (fecha != null && inicio != null) {
            // RN03: nunca hacia el pasado, con la hora de Lima
            if (!fecha.atTime(inicio).isAfter(ahora)) {
                errores.put(fecha.equals(ahora.toLocalDate()) ? "inicio" : "fecha",
                        "No se puede agendar en el pasado: elige una fecha y hora posteriores a ahora.");
            } else if (duracion != null && fin(inicio, duracion) == null) {
                errores.put("duracion", "La cita no puede pasar de la medianoche.");
            }
        }
        if (f.get("motivo").length() > 200) {
            errores.put("motivo", "El motivo no puede pasar de 200 caracteres.");
        }
        return errores;
    }

    /** "2026-10-26" -> fecha, o null si no es una fecha. */
    public static LocalDate fecha(String texto) {
        try {
            return LocalDate.parse(texto);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Hora de inicio en cuartos de hora (08:00, 08:15…), o null. */
    static LocalTime inicio(String texto) {
        LocalTime hora = ValidacionAdmin.hora(texto);
        return hora != null && hora.getMinute() % 15 == 0 && hora.getSecond() == 0 ? hora : null;
    }

    /** Duración en minutos si es una de las permitidas, o null. */
    static Integer duracion(String texto) {
        try {
            int minutos = Integer.parseInt(texto);
            return DURACIONES.contains(minutos) ? minutos : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Hora de fin, o null si la cita pasaría de la medianoche (RN02). */
    static LocalTime fin(LocalTime inicio, int minutos) {
        LocalTime fin = inicio.plusMinutes(minutos);
        return fin.isAfter(inicio) ? fin : null;
    }

    /**
     * RN01: la primera cita que ocupa la agenda (programada o atendida) y se cruza con [inicio, fin).
     * Al reprogramar se pasa la propia cita en "excluir" para no chocar consigo misma (RN12).
     * Se compara el objeto: viene del mismo EntityManager que la lista.
     */
    public static Optional<Cita> cruce(List<Cita> citasDelDia, LocalTime inicio, LocalTime fin, Cita excluir) {
        for (Cita c : citasDelDia) {
            if (c != excluir && c.getEstado().isOcupaAgenda()
                    && ValidacionAdmin.seCruzan(inicio, fin, c.getHoraInicio(), c.getHoraFin())) {
                return Optional.of(c);
            }
        }
        return Optional.empty();
    }

    /** RN02: la cita cabe entera en UN intervalo activo del horario de ese día de la semana. */
    public static boolean dentroDeHorario(List<HorarioOdontologo> horarios, LocalDate fecha, LocalTime inicio, LocalTime fin) {
        for (HorarioOdontologo h : delDia(horarios, fecha)) {
            if (!inicio.isBefore(h.getHoraInicio()) && !fin.isAfter(h.getHoraFin())) {
                return true;
            }
        }
        return false;
    }

    /** Intervalos activos de ese día de la semana, en orden. */
    public static List<HorarioOdontologo> delDia(List<HorarioOdontologo> horarios, LocalDate fecha) {
        int dia = fecha.getDayOfWeek().getValue();
        List<HorarioOdontologo> delDia = new ArrayList<>();
        for (HorarioOdontologo h : horarios) {
            if (h.isActivo() && h.getDiaSemana() == dia) {
                delDia.add(h);
            }
        }
        delDia.sort((a, b) -> a.getHoraInicio().compareTo(b.getHoraInicio()));
        return delDia;
    }

    /** "08:00–13:00, 15:00–19:00", o "" si ese día no atiende. */
    public static String horarioTexto(List<HorarioOdontologo> delDia) {
        StringBuilder texto = new StringBuilder();
        for (HorarioOdontologo h : delDia) {
            if (!texto.isEmpty()) {
                texto.append(", ");
            }
            texto.append(h.getHoraInicio()).append('–').append(h.getHoraFin());
        }
        return texto.toString();
    }
}
