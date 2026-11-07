package com.odontocita.service;

import com.odontocita.dao.TratamientoDao;
import com.odontocita.model.Tratamiento;
import com.odontocita.model.TratamientoException;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import com.odontocita.service.TratamientoService.Datos;
import java.math.BigDecimal;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TratamientoServiceTest {

    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1, "fixture", Role.ADMIN);
    private final TratamientoDao dao = mock(TratamientoDao.class);
    private final TratamientoService service = new TratamientoService(dao);

    @Test
    void normalizesFieldsAndAcceptsLocalDecimalNotation() {
        when(dao.guardar(null, "Control", null, new BigDecimal("25.50"))).thenReturn(7);
        assertEquals(7, service.guardar(ADMIN, null, new Datos(" Control ", "  ", " 25,50 ")));
        service.guardar(ADMIN, 7, new Datos("Control", " Seguimiento ", "99999999.99"));
        verify(dao).guardar(7, "Control", "Seguimiento", new BigDecimal("99999999.99"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "-1", "1.234", "100000000", "1e2", "1,000.00"})
    void rejectsInvalidPrices(String price) {
        assertThrows(TratamientoException.class, () -> service.guardar(ADMIN, null, new Datos("Control", "", price)));
        verifyNoInteractions(dao);
    }

    @Test
    void rejectsMissingOrOversizedText() {
        assertThrows(TratamientoException.class, () -> service.guardar(ADMIN, null, new Datos(" ", "", "0")));
        assertThrows(TratamientoException.class, () -> service.guardar(ADMIN, null, new Datos("a".repeat(101), "", "0")));
        assertThrows(TratamientoException.class, () -> service.guardar(ADMIN, null, new Datos("Control", "a".repeat(251), "0")));
        verifyNoInteractions(dao);
    }

    @Test
    void restrictsAllCatalogOperationsToAdmin() {
        for (Role role : new Role[]{Role.RECEPCION, Role.ODONTOLOGO}) {
            var user = new AuthenticatedUser(2, "fixture", role);
            assertThrows(TratamientoException.class, () -> service.listar(user, "", null, 1));
            assertThrows(TratamientoException.class, () -> service.consultar(user, 1));
            assertThrows(TratamientoException.class, () -> service.guardar(user, null, new Datos("Control", "", "0")));
            assertThrows(TratamientoException.class, () -> service.cambiarEstado(user, 1, false));
        }
        verifyNoInteractions(dao);
    }

    @Test
    void keepsSearchAndStatusWhenPaginating() {
        when(dao.buscar("control", false, 10, 11)).thenReturn(Collections.nCopies(11, new Tratamiento()));
        var page = service.listar(ADMIN, " control ", false, 2);
        assertEquals(10, page.tratamientos().size());
        assertTrue(page.siguiente());
    }
}
