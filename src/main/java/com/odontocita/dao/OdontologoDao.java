package com.odontocita.dao;

import com.odontocita.config.PersistenceConfig;
import com.odontocita.model.Cita;
import com.odontocita.model.Especialidad;
import com.odontocita.model.Odontologo;
import com.odontocita.model.OdontologoData.*;
import com.odontocita.model.OdontologoException;
import static com.odontocita.model.OdontologoException.Motivo.*;
import com.odontocita.model.Usuario;
import com.odontocita.security.Role;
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

public class OdontologoDao implements AutoCloseable {

    private static final String RESUMEN = """
            select new com.odontocita.model.OdontologoData$Resumen(
                o.id, o.nombres, o.apellidos, o.cop, e.id, e.nombre, o.activo)
            from Odontologo o join o.especialidad e
            """;
    private final Supplier<EntityManagerFactory> factorySupplier;
    private final Clock clock;
    private EntityManagerFactory factory;

    public OdontologoDao() {
        this(PersistenceConfig::createEntityManagerFactory, Clock.system(ZoneId.of("America/Lima")));
    }

    public OdontologoDao(Supplier<EntityManagerFactory> factorySupplier, Clock clock) {
        this.factorySupplier = factorySupplier;
        this.clock = clock;
    }

    public List<Resumen> listar(String texto, Integer especialidad, Boolean activo, int offset, int limite) {
        return ejecutar(em -> em.createQuery(RESUMEN + """
                where (:especialidad is null or e.id = :especialidad)
                  and (:activo is null or o.activo = :activo)
                  and (:texto = '' or locate(lower(:texto), lower(concat(o.nombres, ' ', o.apellidos))) > 0
                       or locate(lower(:texto), lower(o.cop)) > 0)
                order by o.apellidos, o.nombres, o.id
                """, Resumen.class).setParameter("texto", texto).setParameter("especialidad", especialidad)
                .setParameter("activo", activo).setFirstResult(offset).setMaxResults(limite).getResultList());
    }

    public Optional<Ficha> consultar(int id, Integer owner) {
        return consultarFicha(id, owner);
    }

    public Optional<Ficha> consultarPropia(int owner) {
        return consultarFicha(null, owner);
    }

    private Optional<Ficha> consultarFicha(Integer id, Integer owner) {
        return ejecutar(em -> {
            var profesional = em.createQuery(RESUMEN + """
                    where (:id is null or o.id = :id) and (:owner is null or o.usuario.id = :owner)
                    """, Resumen.class).setParameter("id", id).setParameter("owner", owner).getSingleResultOrNull();
            if (profesional == null) {
                return Optional.empty();
            }
            var horarios = em.createQuery("""
                    select new com.odontocita.model.OdontologoData$Bloque(
                        h.diaSemana, h.horaInicio, h.horaFin, h.activo)
                    from HorarioOdontologo h join h.odontologo o
                    where (:id is null or o.id = :id) and (:owner is null or o.usuario.id = :owner)
                    order by h.diaSemana, h.horaInicio, h.horaFin, h.id
                    """, Bloque.class).setParameter("id", profesional.id()).setParameter("owner", owner).getResultList();
            return Optional.of(new Ficha(profesional, horarios));
        });
    }

    public List<Opcion> especialidadesActivas() {
        return ejecutar(em -> em.createQuery("""
                select new com.odontocita.model.OdontologoData$Opcion(e.id, e.nombre)
                from Especialidad e where e.activo = true order by e.nombre, e.id
                """, Opcion.class).getResultList());
    }

    public List<Opcion> cuentasElegibles() {
        return ejecutar(em -> em.createQuery("""
                select new com.odontocita.model.OdontologoData$Opcion(u.id, u.username)
                from Usuario u where u.activo = true and u.rol.codigo = :rol
                    and not exists (select o.id from Odontologo o where o.usuario = u)
                order by u.username, u.id
                """, Opcion.class).setParameter("rol", Role.ODONTOLOGO.name()).getResultList());
    }

    public int registrar(Registro registro) {
        return transaccion(em -> {
            var cuenta = em.find(Usuario.class, registro.usuarioId(), LockModeType.PESSIMISTIC_WRITE);
            validarCuenta(cuenta);
            if (!em.createQuery("select o.id from Odontologo o where o.usuario.id = :id", Integer.class)
                    .setParameter("id", registro.usuarioId()).setMaxResults(1).getResultList().isEmpty()) {
                throw new OdontologoException(CUENTA_VINCULADA);
            }
            var datos = registro.datos();
            validarCop(em, datos.cop(), null);
            var especialidad = especialidadActiva(em, datos.especialidadId());
            var profesional = new Odontologo();
            profesional.setNombres(datos.nombres());
            profesional.setApellidos(datos.apellidos());
            profesional.setCop(datos.cop());
            profesional.setEspecialidad(especialidad);
            profesional.setUsuario(cuenta);
            em.persist(profesional);
            return profesional.getId();
        });
    }

    public void editar(int id, Datos datos) {
        transaccion(em -> {
            var actual = bloquear(em, id);
            var cb = em.getCriteriaBuilder();
            var update = cb.createCriteriaUpdate(Odontologo.class);
            var o = update.from(Odontologo.class);
            boolean cambiaNombre = !actual.getNombres().equals(datos.nombres());
            boolean cambiaApellido = !actual.getApellidos().equals(datos.apellidos());
            boolean cambiaCop = !actual.getCop().equals(datos.cop());
            if (cambiaNombre) {
                update.set("nombres", datos.nombres());
            }
            if (cambiaApellido) {
                update.set("apellidos", datos.apellidos());
            }
            if (cambiaCop) {
                validarCop(em, datos.cop(), id);
                update.set("cop", datos.cop());
            }
            boolean cambiaEspecialidad = actual.getEspecialidad().getId() != datos.especialidadId();
            if (cambiaEspecialidad) {
                update.set("especialidad", especialidadActiva(em, datos.especialidadId()));
            }
            if (cambiaEspecialidad || cambiaNombre || cambiaApellido || cambiaCop) {
                update.where(cb.equal(o.get("id"), id));
                comprobarActualizacion(em.createQuery(update).executeUpdate());
            }
            return null;
        });
    }

    public void cambiarEstado(int id, boolean activo) {
        transaccion(em -> {
            var profesional = bloquear(em, id);
            if (profesional.getActivo() == activo) {
                return null;
            }
            if (activo) {
                validarCuenta(profesional.getUsuario());
                especialidadActiva(em, profesional.getEspecialidad().getId());
            } else {
                var ahora = LocalDateTime.now(clock);
                boolean protegida = !em.createQuery("""
                        select c.id from Cita c where c.odontologo.id = :id and c.estado = :estado
                            and (c.fecha > :hoy or (c.fecha = :hoy and c.horaFin > :hora))
                        """, Integer.class).setParameter("id", id).setParameter("estado", Cita.Estado.PROGRAMADA)
                        .setParameter("hoy", ahora.toLocalDate()).setParameter("hora", ahora.toLocalTime().withNano(0))
                        .setMaxResults(1).getResultList().isEmpty();
                if (protegida) {
                    throw new OdontologoException(CITAS_PROTEGIDAS);
                }
            }
            comprobarActualizacion(em.createQuery("update Odontologo o set o.activo = :activo where o.id = :id")
                    .setParameter("activo", activo).setParameter("id", id).executeUpdate());
            return null;
        });
    }

    private static Odontologo bloquear(EntityManager em, int id) {
        var profesional = em.find(Odontologo.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (profesional == null) {
            throw new OdontologoException(NO_ENCONTRADO);
        }
        return profesional;
    }

    private static void validarCuenta(Usuario cuenta) {
        if (cuenta == null || !Boolean.TRUE.equals(cuenta.getActivo())
                || !Role.ODONTOLOGO.name().equals(cuenta.getRol().getCodigo())) {
            throw new OdontologoException(CUENTA_NO_ELEGIBLE);
        }
    }

    private static Especialidad especialidadActiva(EntityManager em, int id) {
        var especialidad = em.find(Especialidad.class, id, LockModeType.PESSIMISTIC_READ);
        if (especialidad == null || !Boolean.TRUE.equals(especialidad.getActivo())) {
            throw new OdontologoException(ESPECIALIDAD_NO_DISPONIBLE);
        }
        return especialidad;
    }

    private static void validarCop(EntityManager em, String cop, Integer id) {
        if (!em.createQuery("""
                select o.id from Odontologo o where o.cop = :cop and (:id is null or o.id <> :id)
                """, Integer.class).setParameter("cop", cop).setParameter("id", id)
                .setMaxResults(1).getResultList().isEmpty()) {
            throw new OdontologoException(COP_DUPLICADO);
        }
    }

    private static void comprobarActualizacion(int filas) {
        if (filas != 1) {
            throw new OdontologoException(CONFLICTO);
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

    private <T> T ejecutar(Function<EntityManager, T> trabajo) {
        try (var em = factory().createEntityManager()) {
            return trabajo.apply(em);
        } catch (OdontologoException failure) {
            throw failure;
        } catch (RuntimeException failure) {
            for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
                if (cause instanceof PessimisticLockException || cause instanceof LockTimeoutException
                        || cause instanceof SQLException sql
                        && (sql.getErrorCode() == 1062 || sql.getErrorCode() == 1205 || sql.getErrorCode() == 1213)) {
                    throw new OdontologoException(CONFLICTO, failure);
                }
            }
            throw new OdontologoException(PERSISTENCIA, failure);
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

