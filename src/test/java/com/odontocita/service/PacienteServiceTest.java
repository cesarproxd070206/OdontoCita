package com.odontocita.service;

import com.odontocita.dao.PacienteDao;
import com.odontocita.model.Paciente;
import java.util.Collections;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PacienteServiceTest {

    private final PacienteDao dao = mock(PacienteDao.class);
    private final PacienteService service = new PacienteService(dao);

    @Test
    void requiresDniNamesAndSurnameAndValidatesOptionalFields() {
        var error = assertThrows(PacienteService.InvalidFormException.class,
                () -> service.save(null, new PacienteForm("7", " ", null, "abc", "2025-02-29")));
        assertEquals(5, error.errors().size());
        verifyNoInteractions(dao);
    }

    @Test
    void acceptsOptionalFieldsAndReportsDuplicateDni() {
        var form = new PacienteForm("70000007", "Ana", "Prueba", " ", null);
        when(dao.save(isNull(), eq("70000007"), any())).thenAnswer(call -> {
            var patient = new Paciente();
            call.<Consumer<Paciente>>getArgument(2).accept(patient);
            assertNull(patient.getTelefono());
            assertNull(patient.getFechaNacimiento());
            return 7;
        }).thenThrow(new PacienteDao.DuplicateDniException());
        assertEquals(7, service.save(null, form));
        assertTrue(assertThrows(PacienteService.InvalidFormException.class,
                () -> service.save(null, form)).errors().containsKey("dni"));
    }

    @Test
    void limitsPageToTenAndChecksWhetherNextPageExists() {
        when(dao.search("Ana Prueba", 10, 11)).thenReturn(Collections.nCopies(11, new Paciente()));
        var page = service.search(" Ana  Prueba ", 2);
        assertEquals(10, page.patients().size());
        assertEquals(2, page.number());
        assertTrue(page.hasNext());
        assertThrows(IllegalArgumentException.class, () -> service.search("", 0));
    }
}
