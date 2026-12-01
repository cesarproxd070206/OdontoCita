package pe.odontocita.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Nombre que se muestra de una cuenta (constancia y agenda)")
class NombreVisibleTest {

    @Test
    @DisplayName("si la cuenta tiene el nombre de la persona, se muestra ese")
    void con_nombre() {
        Usuario u = new Usuario();
        u.setUsername("recepcion");
        u.setNombreCompleto("Milagros Torres Peña");

        assertEquals("Milagros Torres Peña", u.getNombreVisible());
    }

    @ParameterizedTest(name = "sin nombre (\"{0}\") se muestra el usuario")
    @NullSource
    @ValueSource(strings = {"", "   "})
    void sin_nombre(String nombre) {
        Usuario u = new Usuario();
        u.setUsername("dra.rojas");
        u.setNombreCompleto(nombre);

        assertEquals("dra.rojas", u.getNombreVisible());
    }
}
