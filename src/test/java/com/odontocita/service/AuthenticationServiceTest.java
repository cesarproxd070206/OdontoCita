package com.odontocita.service;

import com.odontocita.model.Rol;
import com.odontocita.model.Usuario;
import com.odontocita.security.PasswordHashes;
import com.odontocita.security.Role;
import java.util.Optional;
import java.util.UUID;
import java.util.function.IntPredicate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthenticationServiceTest {

    private static final String PASSWORD = UUID.randomUUID().toString();
    private static final String HASH = PasswordHashes.generate(PASSWORD);
    private static final String USERNAME = "cuenta.sintetica";

    private Usuario user;
    private AuthenticationService service;
    private final IntPredicate activePatient = mock(IntPredicate.class);

    @BeforeEach
    void setUp() {
        user = mock(Usuario.class);
        var role = new Rol();
        role.setCodigo("RECEPCION");
        when(user.getId()).thenReturn(15);
        when(user.getUsername()).thenReturn(USERNAME);
        when(user.getPasswordHash()).thenReturn(HASH);
        when(user.getActivo()).thenReturn(true);
        when(user.getRol()).thenReturn(role);
        service = new AuthenticationService(name -> USERNAME.equals(name)
                ? Optional.of(user) : Optional.empty(), activePatient);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"ADMIN", "RECEPCION", "ODONTOLOGO"})
    void authenticatesSyntheticAccountUsingBcrypt(Role role) {
        user.getRol().setCodigo(role.name());
        assertTrue(PasswordHashes.matches(PASSWORD, HASH));
        var identity = service.authenticate(USERNAME, PASSWORD).orElseThrow();
        assertEquals(USERNAME, identity.username());
        assertEquals(role, identity.role());
        verifyNoInteractions(activePatient);
    }

    @Test
    void patientLoginRequiresAnActiveLinkedRecord() {
        user.getRol().setCodigo("PACIENTE");
        assertTrue(service.authenticate(USERNAME, PASSWORD).isEmpty());
        when(activePatient.test(15)).thenReturn(true);
        assertEquals(Role.PACIENTE, service.authenticate(USERNAME, PASSWORD).orElseThrow().role());
        when(user.getActivo()).thenReturn(false);
        assertTrue(service.authenticate(USERNAME, PASSWORD).isEmpty());
        verify(activePatient, times(2)).test(15);
    }

    @Test
    void rejectsMissingUserAndWrongPassword() {
        assertTrue(service.authenticate("inexistente", PASSWORD).isEmpty());
        assertTrue(service.authenticate(USERNAME, UUID.randomUUID().toString()).isEmpty());
    }

    @Test
    void rejectsInactiveUserAndUnknownRole() {
        when(user.getActivo()).thenReturn(false);
        assertTrue(service.authenticate(USERNAME, PASSWORD).isEmpty());
        when(user.getActivo()).thenReturn(true);
        user.getRol().setCodigo("DESCONOCIDO");
        assertTrue(service.authenticate(USERNAME, PASSWORD).isEmpty());
    }

    @Test
    void rejectsPa1MarkerAndPasswordsBeyondBcryptByteLimit() {
        when(user.getPasswordHash()).thenReturn("SIN_ACCESO_PA1");
        assertTrue(service.authenticate(USERNAME, "SIN_ACCESO_PA1").isEmpty());
        assertFalse(PasswordHashes.matches(PASSWORD, "SIN_ACCESO_PA1"));
        assertFalse(PasswordHashes.accepts("á".repeat(37)));
        assertThrows(IllegalArgumentException.class, () -> PasswordHashes.generate("á".repeat(37)));
    }
}
