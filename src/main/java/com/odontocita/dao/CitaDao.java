package com.odontocita.dao;

import com.odontocita.config.PersistenceConfig;
import com.odontocita.model.Cita;
import com.odontocita.model.Cita.Estado;
import com.odontocita.model.HorarioOdontologo;
import com.odontocita.model.Odontologo;
import com.odontocita.model.Paciente;
import com.odontocita.model.Usuario;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class CitaDao implements AutoCloseable {

    private static final String FETCH = """
            select c from Cita c join fetch c.paciente join fetch c.odontologo
            join fetch c.creadoPor
            """;
    private final Supplier<EntityManagerFactory> factorySupplier;
    private EntityManagerFactory factory;

    public CitaDao() {
        this(PersistenceConfig::createEntityManagerFactory);
    }

    public CitaDao(Supplier<EntityManagerFactory> factorySupplier) {
        this.factorySupplier = factorySupplier;
    }

    public List<Cita> search(LocalDate date, Integer patient, Integer dentist, Estado status,
            Integer owner, int offset, int limit) {
        try (var em = factory().createEntityManager()) {
            var query = em.createQuery(FETCH + """
                    where (:date is null or c.fecha = :date)
                      and (:patient is null or c.paciente.id = :patient)
                      and (:dentist is null or c.odontologo.id = :dentist)
                      and (:status is null or c.estado = :status)
                      and (:owner is null or c.odontologo.usuario.id = :owner)
                    order by c.fecha desc, c.horaInicio desc, c.id desc
                    """, Cita.class);
            return query.setParameter("date", date).setParameter("patient", patient)
                    .setParameter("dentist", dentist).setParameter("status", status)
                    .setParameter("owner", owner).setFirstResult(offset).setMaxResults(limit).getResultList();
        }
    }

    public Cita find(int id, Integer owner) {
        try (var em = factory().createEntityManager()) {
            var cita = em.createQuery(FETCH + """
                    where c.id = :id and (:owner is null or c.odontologo.usuario.id = :owner)
                    """, Cita.class).setParameter("id", id).setParameter("owner", owner).getSingleResultOrNull();
            return required(cita);
        }
    }

    public Choices choices(boolean activeOnly, Integer owner) {
        try (var em = factory().createEntityManager()) {
            var patients = em.createQuery("""
                    select p from Paciente p where (:activeOnly = false or p.activo = true)
                    and (:owner is null or exists (select 1 from Cita c where c.paciente = p
                        and c.odontologo.usuario.id = :owner))
                    order by p.apellidos, p.nombres, p.id
                    """, Paciente.class).setParameter("activeOnly", activeOnly)
                    .setParameter("owner", owner).getResultList();
            var dentists = em.createQuery("""
                    from Odontologo o where (:activeOnly = false or o.activo = true)
                      and (:owner is null or o.usuario.id = :owner)
                    order by o.apellidos, o.nombres, o.id
                    """, Odontologo.class).setParameter("activeOnly", activeOnly)
                    .setParameter("owner", owner).getResultList();
            return new Choices(patients, dentists);
        }
    }

    public Agenda preview(int dentistId, Integer patientId, LocalDate date) {
        try (var em = factory().createEntityManager()) {
            var dentist = required(em.find(Odontologo.class, dentistId));
            var patient = patientId == null ? null : required(em.find(Paciente.class, patientId));
            return agenda(em, dentist, patient, date, null);
        }
    }

    public int reserve(Integer id, Integer patientId, Integer dentistId, LocalDate date,
            LocalTime start, LocalTime end, String reason, int creator, Consumer<Reservation> validate) {
        return transaction(em -> {
            var cita = id == null ? new Cita() : required(em.find(Cita.class, id, LockModeType.PESSIMISTIC_WRITE));
            int targetDentist = id == null ? dentistId : cita.getOdontologo().getId();
            int targetPatient = id == null ? patientId : cita.getPaciente().getId();
            var dentist = required(em.find(Odontologo.class, targetDentist, LockModeType.PESSIMISTIC_WRITE));
            var patient = required(em.find(Paciente.class, targetPatient, LockModeType.PESSIMISTIC_WRITE));
            validate.accept(new Reservation(cita.getEstado(), agenda(em, dentist, patient, date, id)));
            cita.setFecha(date);
            cita.setHoraInicio(start);
            cita.setHoraFin(end);
            if (id == null) {
                cita.setMotivo(reason);
                cita.setPaciente(patient);
                cita.setOdontologo(dentist);
                cita.setCreadoPor(em.getReference(Usuario.class, creator));
                em.persist(cita);
            }
            return cita.getId();
        });
    }

    public void cancel(int id, Consumer<Estado> validate) {
        transaction(em -> {
            var cita = required(em.find(Cita.class, id, LockModeType.PESSIMISTIC_WRITE));
            validate.accept(cita.getEstado());
            cita.setEstado(Estado.CANCELADA);
            return null;
        });
    }

    private Agenda agenda(EntityManager em, Odontologo dentist, Paciente patient, LocalDate date, Integer exclude) {
        var windows = em.createQuery("""
                from HorarioOdontologo h where h.odontologo.id = :dentist
                  and h.activo = true and h.diaSemana = :day order by h.horaInicio
                """, HorarioOdontologo.class).setParameter("dentist", dentist.getId())
                .setParameter("day", (byte) date.getDayOfWeek().getValue()).getResultList();
        var booked = em.createQuery("""
                select c.horaInicio, c.horaFin from Cita c
                where c.fecha = :date and c.estado = :status
                  and (c.odontologo.id = :dentist or c.paciente.id = :patient)
                  and (:exclude is null or c.id <> :exclude)
                order by c.horaInicio
                """, Object[].class).setParameter("date", date).setParameter("status", Estado.PROGRAMADA)
                .setParameter("dentist", dentist.getId()).setParameter("patient", patient == null ? null : patient.getId())
                .setParameter("exclude", exclude).getResultList();
        return new Agenda(Boolean.TRUE.equals(dentist.getActivo()), patient == null || Boolean.TRUE.equals(patient.getActivo()),
                windows.stream().map(h -> new Interval(h.getHoraInicio(), h.getHoraFin())).toList(),
                booked.stream().map(row -> new Interval((LocalTime) row[0], (LocalTime) row[1])).toList());
    }

    private <T> T transaction(Function<EntityManager, T> work) {
        try (var em = factory().createEntityManager()) {
            var tx = em.getTransaction();
            tx.begin();
            try {
                T result = work.apply(em);
                tx.commit();
                return result;
            } catch (RuntimeException failure) {
                try {
                    if (tx.isActive()) {
                        tx.rollback();
                    }
                } catch (RuntimeException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        }
    }

    private static <T> T required(T value) {
        if (value == null) {
            throw new NoSuchElementException();
        }
        return value;
    }

    private synchronized EntityManagerFactory factory() {
        if (factory == null) {
            factory = factorySupplier.get();
        }
        return factory;
    }

    @Override
    public synchronized void close() {
        if (factory != null) {
            factory.close();
            factory = null;
        }
    }

    public record Choices(List<Paciente> patients, List<Odontologo> dentists) {}
    public record Interval(LocalTime start, LocalTime end) {}
    public record Agenda(boolean dentistActive, boolean patientActive, List<Interval> windows, List<Interval> booked) {}
    public record Reservation(Estado status, Agenda agenda) {}
}
