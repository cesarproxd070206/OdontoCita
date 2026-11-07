package com.odontocita.dao;

import com.odontocita.config.PersistenceConfig;
import com.odontocita.model.Atencion;
import com.odontocita.model.AtencionData.*;
import com.odontocita.model.AtencionException;
import static com.odontocita.model.AtencionException.Motivo.*;
import com.odontocita.model.Cita;
import com.odontocita.model.DetalleAtencion;
import com.odontocita.model.Tratamiento;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

public class AtencionDao implements AutoCloseable {

    private static final String RESUMEN = """
            select new com.odontocita.model.AtencionData$Resumen(a.id,
                concat(p.nombres, ' ', p.apellidos), concat(o.nombres, ' ', o.apellidos),
                a.fechaHora, a.total, a.estadoPago)
            from Atencion a join a.cita.paciente p join a.odontologo o
            """;
    private static final String ALCANCE = "(:owner is null or o.usuario.id = :owner)";
    private final Supplier<EntityManagerFactory> factorySupplier;
    private EntityManagerFactory factory;

    public AtencionDao() {
        this(PersistenceConfig::createEntityManagerFactory);
    }

    public AtencionDao(Supplier<EntityManagerFactory> factorySupplier) {
        this.factorySupplier = factorySupplier;
    }

    public List<Resumen> listar(Integer owner, int offset, int limit) {
        return ejecutar(em -> em.createQuery(RESUMEN + " where " + ALCANCE
                + " order by a.fechaHora desc, a.id desc", Resumen.class)
                .setParameter("owner", owner).setFirstResult(offset).setMaxResults(limit).getResultList());
    }

    public Optional<Ficha> consultar(int id, Integer owner, boolean clinica) {
        return ejecutar(em -> {
            var resumen = em.createQuery(RESUMEN + " where a.id = :id and " + ALCANCE, Resumen.class)
                    .setParameter("id", id).setParameter("owner", owner).getSingleResultOrNull();
            if (resumen == null || !clinica) {
                return Optional.ofNullable(resumen);
            }
            var cabecera = em.createQuery("""
                    select c.id, c.fecha, c.horaInicio, c.horaFin, a.observaciones
                    from Atencion a join a.odontologo o join a.cita c
                    where a.id = :id and
                    """ + ALCANCE, Object[].class).setParameter("id", id).setParameter("owner", owner)
                    .getSingleResult();
            var detalles = em.createQuery("""
                    select new com.odontocita.model.AtencionData$Detalle(
                        d.tratamiento.nombre, d.cantidad, d.precioUnitario)
                    from DetalleAtencion d join d.atencion a join a.odontologo o
                    where a.id = :id and
                    """ + ALCANCE + " order by d.id", Detalle.class)
                    .setParameter("id", id).setParameter("owner", owner).getResultList();
            var cita = new CitaVinculada((Integer) cabecera[0], (java.time.LocalDate) cabecera[1],
                    (java.time.LocalTime) cabecera[2], (java.time.LocalTime) cabecera[3]);
            return Optional.of(new Clinica(resumen, cita, (String) cabecera[4], detalles));
        });
    }

    public List<CitaElegible> citasElegibles(int owner, int offset, int limit) {
        return ejecutar(em -> em.createQuery("""
                select new com.odontocita.model.AtencionData$CitaElegible(c.id,
                    concat(p.nombres, ' ', p.apellidos), c.fecha, c.horaInicio, c.horaFin)
                from Cita c join c.paciente p
                where c.odontologo.usuario.id = :owner and c.estado = :estado
                    and not exists (select a.id from Atencion a where a.cita = c)
                order by c.fecha, c.horaInicio, c.id
                """, CitaElegible.class).setParameter("owner", owner)
                .setParameter("estado", Cita.Estado.PROGRAMADA)
                .setFirstResult(offset).setMaxResults(limit).getResultList());
    }

    public List<OpcionTratamiento> tratamientosActivos() {
        return ejecutar(em -> em.createQuery("""
                select new com.odontocita.model.AtencionData$OpcionTratamiento(t.id, t.nombre, t.precio)
                from Tratamiento t where t.activo = true order by t.nombre, t.id
                """, OpcionTratamiento.class).getResultList());
    }

    public int registrar(int owner, Registro registro, Function<List<BigDecimal>, BigDecimal> calcularTotal) {
        return ejecutar(em -> {
            var tx = em.getTransaction();
            tx.begin();
            try {
                var cita = em.find(Cita.class, registro.citaId(), LockModeType.PESSIMISTIC_WRITE);
                if (cita == null) {
                    throw new AtencionException(CITA_INEXISTENTE);
                }
                if (cita.getOdontologo().getUsuario().getId() != owner) {
                    throw new AtencionException(NO_AUTORIZADO);
                }
                if (em.createQuery("select a.id from Atencion a where a.cita = :cita", Integer.class)
                        .setParameter("cita", cita).getSingleResultOrNull() != null) {
                    throw new AtencionException(ATENCION_DUPLICADA);
                }
                if (cita.getEstado() != Cita.Estado.PROGRAMADA) {
                    throw new AtencionException(CITA_NO_ELEGIBLE);
                }
                if (!new Programacion(cita.getFecha(), cita.getHoraInicio(), cita.getHoraFin())
                        .equals(registro.programacion())) {
                    throw new AtencionException(PROGRAMACION_CAMBIADA);
                }
                var detalles = registro.lineas().stream().map(linea -> {
                    var tratamiento = em.find(Tratamiento.class, linea.tratamientoId(), LockModeType.PESSIMISTIC_READ);
                    if (tratamiento == null || !Boolean.TRUE.equals(tratamiento.getActivo())) {
                        throw new AtencionException(TRATAMIENTO_NO_DISPONIBLE);
                    }
                    var detalle = new DetalleAtencion();
                    detalle.setTratamiento(tratamiento);
                    detalle.setCantidad(linea.cantidad());
                    detalle.setPrecioUnitario(tratamiento.getPrecio());
                    return detalle;
                }).toList();
                var atencion = new Atencion();
                atencion.setCita(cita);
                atencion.setOdontologo(cita.getOdontologo());
                atencion.setObservaciones(registro.observaciones());
                atencion.setTotal(calcularTotal.apply(detalles.stream().map(DetalleAtencion::getPrecioUnitario).toList()));
                atencion.setEstadoPago(Atencion.EstadoPago.PENDIENTE);
                em.persist(atencion);
                for (var detalle : detalles) {
                    detalle.setAtencion(atencion);
                    em.persist(detalle);
                }
                int actualizadas = em.createQuery("""
                        update Cita c set c.estado = :atendida
                        where c.id = :id and c.estado = :programada
                        """)
                        .setParameter("atendida", Cita.Estado.ATENDIDA)
                        .setParameter("id", registro.citaId())
                        .setParameter("programada", Cita.Estado.PROGRAMADA)
                        .executeUpdate();
                if (actualizadas != 1) {
                    throw new AtencionException(CONFLICTO);
                }
                tx.commit();
                return atencion.getId();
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
        });
    }

    private <T> T ejecutar(Function<EntityManager, T> action) {
        try (var em = factory().createEntityManager()) {
            return action.apply(em);
        } catch (AtencionException failure) {
            throw failure;
        } catch (RuntimeException failure) {
            for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
                if (cause instanceof jakarta.persistence.PessimisticLockException
                        || cause instanceof jakarta.persistence.LockTimeoutException
                        || cause instanceof SQLException sql
                        && (sql.getErrorCode() == 1062 || sql.getErrorCode() == 1205 || sql.getErrorCode() == 1213)) {
                    throw new AtencionException(CONFLICTO, failure);
                }
            }
            throw new AtencionException(PERSISTENCIA, failure);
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

