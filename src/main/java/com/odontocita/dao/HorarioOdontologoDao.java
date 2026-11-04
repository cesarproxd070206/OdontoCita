package com.odontocita.dao;

import com.odontocita.config.PersistenceConfig;
import com.odontocita.model.Cita;
import com.odontocita.model.HorarioOdontologo;
import com.odontocita.model.HorarioOdontologoData.*;
import com.odontocita.model.HorarioOdontologoException;
import static com.odontocita.model.HorarioOdontologoException.Motivo.*;
import com.odontocita.model.Odontologo;
import com.odontocita.model.OdontologoData.Opcion;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.LockModeType;
import jakarta.persistence.LockTimeoutException;
import jakarta.persistence.PessimisticLockException;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

public class HorarioOdontologoDao implements AutoCloseable {

    private static final String BLOQUES = """
            select new com.odontocita.model.HorarioOdontologoData$Bloque(
                h.id, o.id, h.diaSemana, h.horaInicio, h.horaFin, h.activo)
            from HorarioOdontologo h join h.odontologo o
            """;
    private static final String ORDEN = " order by h.diaSemana, h.horaInicio, h.horaFin, h.id";
    private final Supplier<EntityManagerFactory> factorySupplier;
    private final Clock clock;
    private EntityManagerFactory factory;

    public HorarioOdontologoDao() {
        this(PersistenceConfig::createEntityManagerFactory, Clock.system(ZoneId.of("America/Lima")));
    }

    public HorarioOdontologoDao(Supplier<EntityManagerFactory> factorySupplier, Clock clock) {
        this.factorySupplier = factorySupplier;
        this.clock = clock;
    }

    public List<Bloque> listar(int odontologoId, Integer owner, Boolean activo) {
        return ejecutar(em -> {
            if (em.createQuery("""
                    select o.id from Odontologo o
                    where o.id = :id and (:owner is null or o.usuario.id = :owner)
                    """, Integer.class).setParameter("id", odontologoId).setParameter("owner", owner)
                    .getSingleResultOrNull() == null) {
                throw new HorarioOdontologoException(NO_ENCONTRADO);
            }
            return em.createQuery(BLOQUES + """
                    where o.id = :id and (:owner is null or o.usuario.id = :owner)
                      and (:activo is null or h.activo = :activo)
                    """ + ORDEN, Bloque.class).setParameter("id", odontologoId)
                    .setParameter("owner", owner).setParameter("activo", activo).getResultList();
        });
    }

    public Optional<Bloque> consultar(int bloqueId, Integer owner) {
        return ejecutar(em -> Optional.ofNullable(em.createQuery(BLOQUES + """
                where h.id = :id and (:owner is null or o.usuario.id = :owner)
                """, Bloque.class).setParameter("id", bloqueId).setParameter("owner", owner).getSingleResultOrNull()));
    }

    public List<Opcion> profesionalesElegibles(Integer owner) {
        return profesionales(owner, true);
    }

    public List<Opcion> profesionales(Integer owner, boolean soloActivos) {
        return ejecutar(em -> em.createQuery("""
                select new com.odontocita.model.OdontologoData$Opcion(o.id, concat(o.nombres, ' ', o.apellidos))
                from Odontologo o where (:soloActivos = false or o.activo = true) and (:owner is null or o.usuario.id = :owner)
                order by o.apellidos, o.nombres, o.id
                """, Opcion.class).setParameter("owner", owner).setParameter("soloActivos", soloActivos).getResultList());
    }

    @FunctionalInterface
    public interface ValidarCambio {
        void aceptar(Bloque anterior, Bloque nuevo, List<Bloque> otros, List<CitaProtegida> citas);
    }

    public int guardar(int odontologoId, Integer bloqueId, Franja franja, Boolean activo, ValidarCambio validar) {
        return transaccion(em -> {
            var odontologo = em.find(Odontologo.class, odontologoId, LockModeType.PESSIMISTIC_WRITE);
            if (odontologo == null) throw new HorarioOdontologoException(NO_ENCONTRADO);
            if (!Boolean.TRUE.equals(odontologo.getActivo())) throw new HorarioOdontologoException(ODONTOLOGO_INACTIVO);

            var bloques = em.createQuery(BLOQUES + " where o.id = :id" + ORDEN, Bloque.class)
                    .setParameter("id", odontologoId).getResultList();
            Bloque anterior = bloqueId == null ? null : bloques.stream().filter(b -> b.id() == bloqueId)
                    .findFirst().orElseThrow(() -> new HorarioOdontologoException(NO_ENCONTRADO));
            Franja propuesta = franja == null ? anterior.franja() : franja;
            var nuevo = new Bloque(bloqueId == null ? 0 : bloqueId, odontologoId, (byte) propuesta.dia(),
                    propuesta.inicio(), propuesta.fin(), activo == null ? anterior.activo() : activo);
            if (nuevo.equals(anterior)) return nuevo.id();

            var otros = bloques.stream().filter(b -> b.id() != nuevo.id()).toList();
            var citas = anterior != null && anterior.activo()
                    ? citasProtegidas(em, odontologoId, anterior.dia()) : List.<CitaProtegida>of();
            validar.aceptar(anterior, nuevo, otros, citas);

            if (anterior == null) {
                var horario = new HorarioOdontologo();
                horario.setOdontologo(odontologo);
                horario.setDiaSemana(nuevo.dia());
                horario.setHoraInicio(nuevo.inicio());
                horario.setHoraFin(nuevo.fin());
                horario.setActivo(nuevo.activo());
                em.persist(horario);
                return horario.getId();
            }
            actualizar(em, anterior, nuevo);
            return nuevo.id();
        });
    }

    private List<CitaProtegida> citasProtegidas(EntityManager em, int odontologoId, byte dia) {
        var ahora = LocalDateTime.now(clock);
        return em.createQuery("""
                select new com.odontocita.model.HorarioOdontologoData$CitaProtegida(
                    c.id, c.fecha, c.horaInicio, c.horaFin)
                from Cita c where c.odontologo.id = :id and c.estado = :estado
                    and (c.fecha > :hoy or (c.fecha = :hoy and c.horaFin > :hora))
                order by c.fecha, c.horaInicio, c.id
                """, CitaProtegida.class).setParameter("id", odontologoId)
                .setParameter("estado", Cita.Estado.PROGRAMADA).setParameter("hoy", ahora.toLocalDate())
                .setParameter("hora", ahora.toLocalTime().withNano(0)).getResultList()
                .stream().filter(c -> c.fecha().getDayOfWeek().getValue() == dia).toList();
    }

    private static void actualizar(EntityManager em, Bloque anterior, Bloque nuevo) {
        var cb = em.getCriteriaBuilder();
        var update = cb.createCriteriaUpdate(HorarioOdontologo.class);
        var h = update.from(HorarioOdontologo.class);
        if (anterior.dia() != nuevo.dia()) update.set("diaSemana", nuevo.dia());
        if (!anterior.inicio().equals(nuevo.inicio())) update.set("horaInicio", nuevo.inicio());
        if (!anterior.fin().equals(nuevo.fin())) update.set("horaFin", nuevo.fin());
        if (anterior.activo() != nuevo.activo()) update.set("activo", nuevo.activo());
        update.where(cb.equal(h.get("id"), nuevo.id()));
        if (em.createQuery(update).executeUpdate() != 1) {
            throw new HorarioOdontologoException(CONFLICTO);
        }
    }

    private <T> T transaccion(Function<EntityManager, T> trabajo) {
        return ejecutar(em -> {
            var tx = em.getTransaction();
            tx.begin();
            try {
                T resultado = trabajo.apply(em);
                tx.commit();
                return resultado;
            } catch (RuntimeException failure) {
                try {
                    if (tx.isActive()) tx.rollback();
                } catch (RuntimeException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        });
    }

    private <T> T ejecutar(Function<EntityManager, T> trabajo) {
        try (var em = factory().createEntityManager()) {
            return trabajo.apply(em);
        } catch (HorarioOdontologoException failure) {
            throw failure;
        } catch (RuntimeException failure) {
            for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
                if (cause instanceof PessimisticLockException || cause instanceof LockTimeoutException
                        || cause instanceof SQLException sql
                        && (sql.getErrorCode() == 1205 || sql.getErrorCode() == 1213)) {
                    throw new HorarioOdontologoException(CONFLICTO, failure);
                }
            }
            throw new HorarioOdontologoException(PERSISTENCIA, failure);
        }
    }

    private synchronized EntityManagerFactory factory() {
        if (factory == null) factory = factorySupplier.get();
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

