package com.odontocita.dao;

import com.odontocita.config.PersistenceConfig;
import com.odontocita.model.Paciente;
import com.odontocita.model.Rol;
import com.odontocita.model.Usuario;
import com.odontocita.security.Role;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.LockModeType;
import java.sql.SQLException;
import java.util.function.Function;
import java.util.function.Supplier;

public class InvitacionPacienteDao implements AutoCloseable {

    public enum Activacion { COMPLETADA, CODIGO_INVALIDO, USUARIO_DUPLICADO }

    public record Ficha(int id, String nombre, boolean activa, boolean vinculada, Long invitacionId, String estado) {}

    private static final String REVOCAR = """
            update invitacion_paciente set revocado_en = utc_timestamp(6)
            where id_paciente = :paciente and consumido_en is null and revocado_en is null
                and vence_en > utc_timestamp(6)
            """;
    private final Supplier<EntityManagerFactory> factorySupplier;
    private EntityManagerFactory factory;

    public InvitacionPacienteDao() {
        this(PersistenceConfig::createEntityManagerFactory);
    }

    public InvitacionPacienteDao(Supplier<EntityManagerFactory> factorySupplier) {
        this.factorySupplier = factorySupplier;
    }

    public Ficha consultar(int id) {
        try (var em = factory().createEntityManager()) {
            var ficha = paciente(em, id, LockModeType.NONE);
            var invitaciones = em.createNativeQuery("""
                    select id_invitacion, case
                        when consumido_en is not null then 'Consumida'
                        when revocado_en is not null then 'Revocada'
                        when vence_en <= utc_timestamp(6) then 'Vencida'
                        else 'Vigente' end
                    from invitacion_paciente where id_paciente = :paciente
                    order by id_invitacion desc
                    """, Object[].class).setParameter("paciente", id).setMaxResults(1).getResultList();
            var ultima = invitaciones.isEmpty() ? null : (Object[]) invitaciones.getFirst();
            return new Ficha(id, ficha.getNombres() + " " + ficha.getApellidos(), Boolean.TRUE.equals(ficha.getActivo()),
                    ficha.getUsuario() != null, ultima == null ? null : ((Number) ultima[0]).longValue(),
                    ultima == null ? "Sin invitación" : (String) ultima[1]);
        }
    }

    public boolean emitir(int id, int emisor, byte[] huella) {
        return transaccion(em -> {
            var ficha = paciente(em, id, LockModeType.PESSIMISTIC_WRITE);
            verificarEmisor(em, emisor);
            if (!disponible(ficha)) return false;
            em.createNativeQuery(REVOCAR).setParameter("paciente", id).executeUpdate();
            em.createNativeQuery("""
                    insert into invitacion_paciente (id_paciente, id_emisor, token_hash, creado_en, vence_en)
                    values (:paciente, :emisor, :huella, utc_timestamp(6), utc_timestamp(6) + interval 24 hour)
                    """).setParameter("paciente", id).setParameter("emisor", emisor)
                    .setParameter("huella", huella).executeUpdate();
            return true;
        });
    }

    public boolean revocar(int id, long invitacionId, int emisor) {
        return transaccion(em -> {
            paciente(em, id, LockModeType.PESSIMISTIC_WRITE);
            verificarEmisor(em, emisor);
            return em.createNativeQuery(REVOCAR + " and id_invitacion = :invitacion")
                    .setParameter("paciente", id).setParameter("invitacion", invitacionId).executeUpdate() == 1;
        });
    }

    public Activacion activar(byte[] huella, String nombreUsuario, String passwordHash) {
        try {
            return transaccion(em -> {
                var candidatas = em.createNativeQuery("""
                        select id_paciente from invitacion_paciente where token_hash = :huella
                        """, Integer.class).setParameter("huella", huella).getResultList();
                if (candidatas.isEmpty()) return Activacion.CODIGO_INVALIDO;
                int id = (Integer) candidatas.getFirst();
                var ficha = paciente(em, id, LockModeType.PESSIMISTIC_WRITE);
                if (!disponible(ficha)) return Activacion.CODIGO_INVALIDO;
                int consumidas = em.createNativeQuery("""
                        update invitacion_paciente set consumido_en = utc_timestamp(6)
                        where token_hash = :huella and id_paciente = :paciente
                            and consumido_en is null and revocado_en is null and vence_en > utc_timestamp(6)
                        """).setParameter("huella", huella).setParameter("paciente", id).executeUpdate();
                if (consumidas != 1) return Activacion.CODIGO_INVALIDO;

                var rol = em.createQuery("from Rol r where r.codigo = :codigo", Rol.class)
                        .setParameter("codigo", Role.PACIENTE.name()).getSingleResult();
                var cuenta = new Usuario();
                cuenta.setUsername(nombreUsuario);
                cuenta.setPasswordHash(passwordHash);
                cuenta.setRol(rol);
                em.persist(cuenta);
                ficha.setUsuario(cuenta);
                return Activacion.COMPLETADA;
            });
        } catch (RuntimeException failure) {
            for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
                if (cause instanceof SQLException sql && sql.getErrorCode() == 1062) {
                    return Activacion.USUARIO_DUPLICADO;
                }
            }
            throw failure;
        }
    }

    private static Paciente paciente(EntityManager em, int id, LockModeType bloqueo) {
        var ficha = em.find(Paciente.class, id, bloqueo);
        if (ficha == null) throw new java.util.NoSuchElementException();
        return ficha;
    }

    private static boolean disponible(Paciente ficha) {
        return Boolean.TRUE.equals(ficha.getActivo()) && ficha.getUsuario() == null;
    }

    private static void verificarEmisor(EntityManager em, int id) {
        var cuenta = em.find(Usuario.class, id);
        if (cuenta == null || !Boolean.TRUE.equals(cuenta.getActivo()) || !"ADMIN".equals(cuenta.getRol().getCodigo())) {
            throw new SecurityException();
        }
    }

    private <T> T transaccion(Function<EntityManager, T> operacion) {
        try (var em = factory().createEntityManager()) {
            var tx = em.getTransaction();
            tx.begin();
            try {
                T resultado = operacion.apply(em);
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
