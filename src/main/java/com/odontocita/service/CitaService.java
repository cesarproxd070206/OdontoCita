package com.odontocita.service;

import com.odontocita.dao.CitaDao;
import com.odontocita.dao.CitaDao.Agenda;
import com.odontocita.dao.CitaDao.Interval;
import com.odontocita.model.Cita;
import com.odontocita.model.Cita.Estado;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class CitaService {

    private static final int PAGE_SIZE = 10;
    private final CitaDao dao;
    private final Clock clock;

    public CitaService(CitaDao dao, Clock clock) {
        this.dao = dao;
        this.clock = clock;
    }

    public static boolean canWrite(AuthenticatedUser user) {
        return user.role() == Role.ADMIN || user.role() == Role.RECEPCION;
    }

    public Page search(AuthenticatedUser user, LocalDate date, Integer patient, Integer dentist, Estado status, int page) {
        if (page < 1 || page >= Integer.MAX_VALUE / PAGE_SIZE) {
            throw new IllegalArgumentException("Página inválida.");
        }
        var rows = dao.search(date, patient, dentist, status, owner(user), (page - 1) * PAGE_SIZE, PAGE_SIZE + 1);
        return new Page(rows.subList(0, Math.min(rows.size(), PAGE_SIZE)), rows.size() > PAGE_SIZE);
    }

    public Cita find(AuthenticatedUser user, int id) {
        return dao.find(id, owner(user));
    }

    public CitaDao.Choices choices(AuthenticatedUser user, boolean activeOnly) {
        return dao.choices(activeOnly, owner(user));
    }

    public List<Interval> availability(AuthenticatedUser user, int dentist, Integer patient, LocalDate date) {
        requireWriter(user);
        LocalDateTime now = LocalDateTime.now(clock);
        if (date.isBefore(now.toLocalDate())) {
            throw new IllegalArgumentException("Selecciona una fecha de hoy o posterior.");
        }
        Agenda agenda = dao.preview(dentist, patient, date);
        requireActive(agenda);
        LocalTime earliest = date.equals(now.toLocalDate())
                ? now.toLocalTime().withSecond(0).withNano(0) : LocalTime.MIN;
        if (date.equals(now.toLocalDate()) && earliest.isBefore(now.toLocalTime())) {
            if (earliest.equals(LocalTime.of(23, 59))) {
                return List.of();
            }
            earliest = earliest.plusMinutes(1);
        }
        var free = new ArrayList<Interval>();
        var booked = agenda.booked().stream().sorted(Comparator.comparing(Interval::start)).toList();
        for (var window : agenda.windows()) {
            LocalTime cursor = window.start().isAfter(earliest) ? window.start() : earliest;
            for (var block : booked) {
                if (!cursor.isBefore(window.end()) || !block.start().isBefore(window.end())) {
                    break;
                }
                if (!block.end().isAfter(cursor)) {
                    continue;
                }
                if (block.start().isAfter(cursor)) {
                    free.add(new Interval(cursor, block.start()));
                }
                cursor = block.end();
            }
            if (cursor.isBefore(window.end())) {
                free.add(new Interval(cursor, window.end()));
            }
        }
        return free.stream().distinct().sorted(Comparator.comparing(Interval::start)).toList();
    }

    public int save(AuthenticatedUser user, Integer id, Integer patient, Integer dentist, LocalDate date,
            LocalTime start, LocalTime end, String reason) {
        requireWriter(user);
        if (id == null && (patient == null || dentist == null)) {
            throw new IllegalArgumentException("Selecciona un paciente y un odontólogo.");
        }
        if (date == null || date.getYear() > 9999 || start == null || end == null || !start.isBefore(end)
                || start.getNano() != 0 || end.getNano() != 0) {
            throw new IllegalArgumentException("Indica una fecha y un intervalo con inicio anterior al fin.");
        }
        String cleanReason = reason == null ? "" : reason.strip();
        if (cleanReason.codePointCount(0, cleanReason.length()) > 200) {
            throw new IllegalArgumentException("El motivo admite hasta 200 caracteres.");
        }
        requireFuture(date, start);
        return dao.reserve(id, patient, dentist, date, start, end, cleanReason.isEmpty() ? null : cleanReason,
                user.id(), reservation -> {
                    requireScheduled(reservation.status());
                    requireFuture(date, start);
                    var agenda = reservation.agenda();
                    requireActive(agenda);
                    if (agenda.windows().stream().noneMatch(w -> !start.isBefore(w.start()) && !end.isAfter(w.end()))) {
                        throw new IllegalArgumentException("La cita debe quedar dentro de una franja activa del odontólogo.");
                    }
                    if (agenda.booked().stream().anyMatch(b -> b.start().isBefore(end) && b.end().isAfter(start))) {
                        throw new IllegalArgumentException("El odontólogo o el paciente ya tiene una cita en ese intervalo.");
                    }
                });
    }

    public void cancel(AuthenticatedUser user, int id) {
        requireWriter(user);
        dao.cancel(id, CitaService::requireScheduled);
    }

    private void requireFuture(LocalDate date, LocalTime start) {
        if (LocalDateTime.of(date, start).isBefore(LocalDateTime.now(clock))) {
            throw new IllegalArgumentException("La cita no puede empezar en el pasado.");
        }
    }

    private static void requireActive(Agenda agenda) {
        if (!agenda.dentistActive() || !agenda.patientActive()) {
            throw new IllegalArgumentException("El paciente y el odontólogo deben estar activos.");
        }
    }

    private static void requireScheduled(Estado status) {
        if (status != Estado.PROGRAMADA) {
            throw new IllegalArgumentException("Solo se puede modificar una cita programada.");
        }
    }

    private static Integer owner(AuthenticatedUser user) {
        return user.role() == Role.ODONTOLOGO ? user.id() : null;
    }

    private static void requireWriter(AuthenticatedUser user) {
        if (!canWrite(user)) {
            throw new SecurityException();
        }
    }

    public record Page(List<Cita> rows, boolean hasNext) {}
}
