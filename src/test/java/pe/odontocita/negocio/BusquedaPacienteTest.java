package pe.odontocita.negocio;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Búsqueda de pacientes")
class BusquedaPacienteTest {

    @Test
    @DisplayName("separa lo buscado en palabras")
    void palabras_should_separar_when_variasPalabras() {
        assertArrayEquals(new String[] {"ana", "ramirez"}, PacienteNegocio.palabras("  ana   ramirez "));
    }

    @Test
    @DisplayName("sin texto no filtra por palabras")
    void palabras_should_devolverVacio_when_textoVacioONulo() {
        assertEquals(0, PacienteNegocio.palabras("   ").length);
        assertEquals(0, PacienteNegocio.palabras(null).length);
    }

    @Test
    @DisplayName("usa como máximo 4 palabras")
    void palabras_should_limitarA4() {
        assertEquals(4, PacienteNegocio.palabras("a b c d e f").length);
    }

    @Test
    @DisplayName("reconoce el DNI repetido aunque venga envuelto en otras excepciones")
    void violaRestriccion_should_encontrarla_en_las_causas() {
        Exception sql = new Exception("Violation of UNIQUE KEY constraint 'uq_paciente_dni'");
        PersistenceException envuelta = new PersistenceException("error al confirmar", sql);

        assertTrue(pe.odontocita.util.Transaccion.violaRestriccion(envuelta, "uq_paciente_dni"));
        assertFalse(pe.odontocita.util.Transaccion.violaRestriccion(envuelta, "uq_usuario_username"));
    }
}
