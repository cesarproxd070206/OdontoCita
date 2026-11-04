package com.odontocita.dao;

import com.odontocita.config.PersistenceConfig;
import com.odontocita.model.Cita;
import com.odontocita.model.Cita.Estado;
import jakarta.persistence.EntityManagerFactory;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;
import org.hibernate.FlushMode;
import org.hibernate.Session;

public class DashboardDao implements AutoCloseable {

    private static final String SCOPE = "(:owner is null or c.odontologo.usuario.id = :owner)";
    private static final String FUTURE = "(c.fecha > :cutoffDate or (c.fecha = :cutoffDate and c.horaInicio >= :cutoffTime))";
    private static final String WITH_PATIENT = "select c from Cita c join fetch c.paciente ";
    private final Supplier<EntityManagerFactory> factorySupplier;
    private EntityManagerFactory factory;

    public DashboardDao() {
        this(PersistenceConfig::createEntityManagerFactory);
    }

    public DashboardDao(Supplier<EntityManagerFactory> factorySupplier) {
        this.factorySupplier = factorySupplier;
    }

    public Snapshot read(Integer owner, LocalDate today, LocalDateTime cutoff) {
        try (var em = factory().createEntityManager()) {
            var session = em.unwrap(Session.class);
            session.setDefaultReadOnly(true);
            session.setHibernateFlushMode(FlushMode.MANUAL);
            var tx = em.getTransaction();
            tx.begin();
            try {
                long activePatients = em.createQuery("""
                        select count(p) from Paciente p where p.activo = true
                        and (:owner is null or exists (select 1 from Cita c
                            where c.paciente = p and c.odontologo.usuario.id = :owner))
                        """, Long.class).setParameter("owner", owner).getSingleResult();
                var counts = em.createQuery("""
                        select count(case when c.estado = :scheduled and c.fecha = :today then 1 else null end),
                               count(case when c.estado = :scheduled and %s then 1 else null end),
                               count(case when c.estado = :cancelled then 1 else null end)
                        from Cita c where %s
                        """.formatted(FUTURE, SCOPE), Object[].class)
                        .setParameter("owner", owner).setParameter("today", today)
                        .setParameter("cutoffDate", cutoff.toLocalDate()).setParameter("cutoffTime", cutoff.toLocalTime())
                        .setParameter("scheduled", Estado.PROGRAMADA).setParameter("cancelled", Estado.CANCELADA)
                        .getSingleResult();
                var upcoming = em.createQuery(WITH_PATIENT + "join fetch c.odontologo where " + SCOPE
                        + " and c.estado = :scheduled and " + FUTURE
                        + " order by c.fecha, c.horaInicio, c.id", Cita.class)
                        .setParameter("owner", owner).setParameter("cutoffDate", cutoff.toLocalDate())
                        .setParameter("cutoffTime", cutoff.toLocalTime())
                        .setParameter("scheduled", Estado.PROGRAMADA).setMaxResults(5).getResultList();
                var activity = em.createQuery(WITH_PATIENT + "where " + SCOPE
                        + " order by c.creadoEn desc, c.id desc", Cita.class)
                        .setParameter("owner", owner).setMaxResults(4).getResultList();
                tx.commit();
                return new Snapshot(activePatients, (Long) counts[0], (Long) counts[1], (Long) counts[2],
                        upcoming, activity);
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

    public record Snapshot(long activePatients, long scheduledToday, long upcomingCount, long cancelled,
            List<Cita> upcoming, List<Cita> activity) {}
}
