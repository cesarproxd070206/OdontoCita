package com.odontocita.dao;

import com.odontocita.config.PersistenceConfig;
import com.odontocita.model.Usuario;
import jakarta.persistence.EntityManagerFactory;
import java.util.Optional;
import java.util.function.Supplier;

public final class UsuarioDao implements AutoCloseable {

    private final Supplier<EntityManagerFactory> factorySupplier;
    private EntityManagerFactory factory;

    public UsuarioDao() {
        this(PersistenceConfig::createEntityManagerFactory);
    }

    public UsuarioDao(Supplier<EntityManagerFactory> factorySupplier) {
        this.factorySupplier = factorySupplier;
    }

    public Optional<Usuario> findByUsername(String username) {
        try (var entityManager = factory().createEntityManager()) {
            var user = entityManager.createQuery("""
                    select u from Usuario u
                    join fetch u.rol
                    where u.username = :username
                    """, Usuario.class)
                    .setParameter("username", username)
                    .setHint("org.hibernate.readOnly", true)
                    .getSingleResultOrNull();
            return Optional.ofNullable(user);
        }
    }

    public Optional<String> findActivePatientName(int userId) {
        try (var em = factory().createEntityManager()) {
            return Optional.ofNullable(em.createQuery("""
                    select concat(p.nombres, ' ', p.apellidos)
                    from Paciente p join p.usuario u
                    where u.id = :id and u.activo = true and p.activo = true and u.rol.codigo = 'PACIENTE'
                    """, String.class).setParameter("id", userId).getSingleResultOrNull());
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
