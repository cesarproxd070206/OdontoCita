package com.odontocita.dao;

import com.odontocita.config.PersistenceConfig;
import com.odontocita.model.Paciente;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.hibernate.exception.ConstraintViolationException;

public class PacienteDao implements AutoCloseable {

    private final Supplier<EntityManagerFactory> factorySupplier;
    private EntityManagerFactory factory;

    public PacienteDao() {
        this(PersistenceConfig::createEntityManagerFactory);
    }

    public PacienteDao(Supplier<EntityManagerFactory> factorySupplier) {
        this.factorySupplier = factorySupplier;
    }

    public List<Paciente> search(String term, int offset, int limit) {
        String filter = "";
        String parameter = term;
        if (term.matches("[0-9]{8}")) {
            filter = "where p.dni = :term ";
        } else if (!term.isEmpty()) {
            filter = """
                    where concat(concat(p.nombres, ' '), p.apellidos) like :term escape '!'
                       or concat(concat(p.apellidos, ' '), p.nombres) like :term escape '!'
                    """;
            parameter = "%" + term.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        }
        try (var em = factory().createEntityManager()) {
            var query = em.createQuery("select p from Paciente p " + filter
                    + "order by p.apellidos, p.nombres, p.id", Paciente.class);
            if (!filter.isEmpty()) {
                query.setParameter("term", parameter);
            }
            return query.setFirstResult(offset).setMaxResults(limit).getResultList();
        }
    }

    public Paciente find(int id) {
        try (var em = factory().createEntityManager()) {
            var patient = em.find(Paciente.class, id);
            if (patient == null) {
                throw new NoSuchElementException();
            }
            return patient;
        }
    }

    public int save(Integer id, String dni, Consumer<Paciente> applyFields) {
        try (var em = factory().createEntityManager()) {
            var tx = em.getTransaction();
            tx.begin();
            try {
                var patient = id == null ? new Paciente() : em.find(Paciente.class, id, LockModeType.PESSIMISTIC_WRITE);
                if (patient == null) {
                    throw new NoSuchElementException();
                }
                var existing = em.createQuery("select p.id from Paciente p where p.dni = :dni", Integer.class)
                        .setParameter("dni", dni).getSingleResultOrNull();
                if (existing != null && !existing.equals(id)) {
                    throw new DuplicateDniException();
                }

                applyFields.accept(patient);
                if (id == null) {
                    em.persist(patient);
                }
                tx.commit();
                return patient.getId();
            } catch (RuntimeException failure) {
                try {
                    if (tx.isActive()) {
                        tx.rollback();
                    }
                } catch (RuntimeException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
                    if (cause instanceof ConstraintViolationException violation && violation.getErrorCode() == 1062) {
                        throw new DuplicateDniException();
                    }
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

    public static final class DuplicateDniException extends RuntimeException {
    }
}
