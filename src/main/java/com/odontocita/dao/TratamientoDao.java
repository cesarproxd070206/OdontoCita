package com.odontocita.dao;

import com.odontocita.config.PersistenceConfig;
import com.odontocita.model.Tratamiento;
import com.odontocita.model.TratamientoException;
import static com.odontocita.model.TratamientoException.Motivo.*;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class TratamientoDao implements AutoCloseable {

    public record Indicadores(long total, long activos, long inactivos) {}

    private final Supplier<EntityManagerFactory> factorySupplier;
    private EntityManagerFactory factory;

    public TratamientoDao() {
        this(PersistenceConfig::createEntityManagerFactory);
    }

    public TratamientoDao(Supplier<EntityManagerFactory> factorySupplier) {
        this.factorySupplier = factorySupplier;
    }

    public List<Tratamiento> buscar(String texto, Boolean activo, int offset, int limite) {
        String patron = "%" + texto.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        try (var em = factory().createEntityManager()) {
            return em.createQuery("""
                    select t from Tratamiento t
                    where (:activo is null or t.activo = :activo)
                        and (t.nombre like :texto escape '!' or t.descripcion like :texto escape '!')
                    order by t.nombre, t.id
                    """, Tratamiento.class)
                    .setParameter("activo", activo).setParameter("texto", patron)
                    .setFirstResult(offset).setMaxResults(limite).getResultList();
        }
    }

    public Indicadores indicadores() {
        try (var em = factory().createEntityManager()) {
            return em.createQuery("""
                    select new com.odontocita.dao.TratamientoDao$Indicadores(
                        count(t), count(case when t.activo = true then 1 else null end),
                        count(case when t.activo = false then 1 else null end))
                    from Tratamiento t
                    """, Indicadores.class).getSingleResult();
        }
    }

    public Optional<Tratamiento> consultar(int id) {
        try (var em = factory().createEntityManager()) {
            return Optional.ofNullable(em.find(Tratamiento.class, id));
        }
    }

    public int guardar(Integer id, String nombre, String descripcion, BigDecimal precio) {
        return escribir(id, tratamiento -> {
            tratamiento.setNombre(nombre);
            tratamiento.setDescripcion(descripcion);
            tratamiento.setPrecio(precio);
        }, nombre);
    }

    public void cambiarEstado(int id, boolean activo) {
        escribir(id, tratamiento -> tratamiento.setActivo(activo), null);
    }

    private int escribir(Integer id, Consumer<Tratamiento> cambios, String nombreNuevo) {
        try (var em = factory().createEntityManager()) {
            var tx = em.getTransaction();
            tx.begin();
            try {
                var tratamiento = id == null ? new Tratamiento()
                        : em.find(Tratamiento.class, id, LockModeType.PESSIMISTIC_WRITE);
                if (tratamiento == null) {
                    throw new TratamientoException(NO_ENCONTRADO, "No se encontró el tratamiento.");
                }
                if (id != null && nombreNuevo != null && !nombreNuevo.equals(tratamiento.getNombre())
                        && !em.createQuery("""
                                select d.id from DetalleAtencion d where d.tratamiento.id = :id
                                """, Integer.class).setParameter("id", id).setMaxResults(1).getResultList().isEmpty()) {
                    throw new TratamientoException(NOMBRE_HISTORICO,
                            "El nombre se conserva porque el tratamiento tiene historial clínico.");
                }
                cambios.accept(tratamiento);
                if (id == null) {
                    em.persist(tratamiento);
                }
                tx.commit();
                return tratamiento.getId();
            } catch (RuntimeException failure) {
                try {
                    if (tx.isActive()) {
                        tx.rollback();
                    }
                } catch (RuntimeException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
                    if (cause instanceof SQLException sql && sql.getErrorCode() == 1062) {
                        throw new TratamientoException(NOMBRE_DUPLICADO, "Ya existe un tratamiento con ese nombre.");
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
}
