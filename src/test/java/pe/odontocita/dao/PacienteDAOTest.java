package pe.odontocita.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Comodines de LIKE en la búsqueda")
class PacienteDAOTest {

    @ParameterizedTest(name = "\"{0}\" se busca como \"{1}\"")
    @CsvSource(delimiter = '|', value = {
        "rios|rios",
        "100%|100\\%",
        "a_b|a\\_b",
        "c:\\x|c:\\\\x"
    })
    void escaparLike_should_tratarComodinesComoTexto(String escrito, String esperado) {
        assertEquals(esperado, PacienteDAO.escaparLike(escrito));
    }
}
