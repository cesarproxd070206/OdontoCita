package com.odontocita.service;

import com.odontocita.dao.DashboardDao;
import com.odontocita.model.Cita;
import com.odontocita.security.AuthenticatedUser;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public final class DashboardService {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final Locale SPANISH = Locale.forLanguageTag("es-PE");
    private static final DateTimeFormatter FULL_DATE =
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' uuuu", SPANISH);
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("dd MMM uuuu", SPANISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", SPANISH);

    private final DashboardDao dao;
    private final Clock clock;

    public DashboardService(DashboardDao dao, Clock clock) {
        this.dao = dao;
        this.clock = clock.withZone(LIMA);
    }

    public String currentDate() {
        return LocalDateTime.now(clock).format(FULL_DATE);
    }

    public Overview load(AuthenticatedUser user) {
        LocalDateTime now = LocalDateTime.now(clock);
        Integer owner = CitaService.canWrite(user) ? null : user.id();
        LocalDateTime cutoff = now.getNano() == 0 ? now : now.withNano(0).plusSeconds(1);
        var data = dao.read(owner, now.toLocalDate(), cutoff);
        return new Overview(data.activePatients(), data.scheduledToday(), data.upcomingCount(), data.cancelled(),
                data.upcoming().stream().map(this::upcoming).toList(),
                data.activity().stream().map(this::activity).toList());
    }

    private Upcoming upcoming(Cita cita) {
        var dentist = cita.getOdontologo();
        return new Upcoming(cita.getId(), patientName(cita), dentist.getNombres() + " " + dentist.getApellidos(),
                cita.getFecha().format(SHORT_DATE), cita.getHoraInicio().format(TIME),
                cita.getHoraFin().format(TIME), cita.getEstado().name());
    }

    private Activity activity(Cita cita) {
        var created = cita.getCreadoEn();
        return new Activity(cita.getId(), patientName(cita),
                created.format(SHORT_DATE) + " · " + created.format(TIME));
    }

    private String patientName(Cita cita) {
        return cita.getPaciente().getNombres() + " " + cita.getPaciente().getApellidos();
    }

    public record Overview(long activePatients, long scheduledToday, long upcomingCount, long cancelled,
            List<Upcoming> upcoming, List<Activity> activity) {}
    public record Upcoming(int id, String patient, String dentist, String date, String start, String end, String status) {}
    public record Activity(int id, String patient, String timestamp) {}
}
