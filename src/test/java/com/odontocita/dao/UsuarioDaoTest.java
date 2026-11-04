package com.odontocita.dao;

import com.odontocita.model.Usuario;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class UsuarioDaoTest {

    @Test
    @SuppressWarnings("unchecked")
    void findsExistingUserAndReturnsEmptyForMissingUser() {
        var factory = mock(EntityManagerFactory.class);
        var firstManager = mock(EntityManager.class);
        var secondManager = mock(EntityManager.class);
        TypedQuery<Usuario> query = mock(TypedQuery.class);
        var user = new Usuario();
        when(factory.createEntityManager()).thenReturn(firstManager, secondManager);
        when(firstManager.createQuery(contains("join fetch u.rol"), eq(Usuario.class))).thenReturn(query);
        when(secondManager.createQuery(contains("join fetch u.rol"), eq(Usuario.class))).thenReturn(query);
        when(query.setParameter(eq("username"), anyString())).thenReturn(query);
        when(query.setHint("org.hibernate.readOnly", true)).thenReturn(query);
        when(query.getSingleResultOrNull()).thenReturn(user, (Usuario) null);

        try (var dao = new UsuarioDao(() -> factory)) {
            assertSame(user, dao.findByUsername("existente").orElseThrow());
            assertTrue(dao.findByUsername("inexistente").isEmpty());
        }

        verify(query).setParameter("username", "existente");
        verify(query).setParameter("username", "inexistente");
        verify(firstManager).close();
        verify(secondManager).close();
        verify(factory).close();
    }
}
