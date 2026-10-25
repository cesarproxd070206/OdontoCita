package pe.odontocita.negocio;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pe.odontocita.modelo.Paciente;

@DisplayName("Validación de pacientes (RF07)")
class ValidacionPacienteTest {

    private static final LocalDate HOY = LocalDate.of(2026, 10, 24);

    /** Un formulario válido; cada prueba cambia solo el campo que le interesa. */
    private static FormularioPaciente formulario(String... cambios) {
        Map<String, String[]> datos = new HashMap<>();
        datos.put("dni", new String[] {"45128763"});
        datos.put("nombres", new String[] {"María José"});
        datos.put("apellidos", new String[] {"Quispe Huamán"});
        datos.put("telefono", new String[] {"987654321"});
        datos.put("correo", new String[] {"maria@correo.pe"});
        datos.put("fechaNacimiento", new String[] {"1990-03-14"});
        datos.put("alergias", new String[] {""});
        for (int i = 0; i < cambios.length; i += 2) {
            datos.put(cambios[i], new String[] {cambios[i + 1]});
        }
        return FormularioPaciente.desde(datos);
    }

    @Test
    @DisplayName("un formulario completo y correcto no tiene errores")
    void validar_should_devolverSinErrores_when_datosCorrectos() {
        Map<String, String> errores = ValidacionPaciente.validar(formulario(), HOY);

        assertTrue(errores.isEmpty(), () -> "Errores inesperados: " + errores);
    }

    @Test
    @DisplayName("los campos opcionales pueden quedar vacíos")
    void validar_should_aceptar_when_opcionalesVacios() {
        FormularioPaciente f = formulario("telefono", "", "correo", "", "fechaNacimiento", "", "alergias", "");

        assertTrue(ValidacionPaciente.validar(f, HOY).isEmpty());
    }

    @Nested
    @DisplayName("DNI")
    class Dni {

        @ParameterizedTest(name = "rechaza \"{0}\"")
        @ValueSource(strings = {"", "1234567", "123456789", "4512876A", "45 28763"})
        void rechaza_dni_invalido(String dni) {
            assertTrue(ValidacionPaciente.validar(formulario("dni", dni), HOY).containsKey("dni"));
        }

        @Test
        @DisplayName("quita los espacios de los extremos antes de validar")
        void acepta_dni_con_espacios_alrededor() {
            assertTrue(ValidacionPaciente.validar(formulario("dni", "  45128763  "), HOY).isEmpty());
        }
    }

    @Nested
    @DisplayName("Nombres y apellidos")
    class Nombres {

        @ParameterizedTest(name = "acepta \"{0}\"")
        @ValueSource(strings = {"Ñuflo", "María José", "O'Brien", "Ruiz-Tagle", "Ana"})
        void acepta_nombres_reales(String nombre) {
            assertTrue(ValidacionPaciente.validar(formulario("nombres", nombre), HOY).isEmpty());
        }

        @ParameterizedTest(name = "rechaza \"{0}\"")
        @ValueSource(strings = {"", "A", "Juan3", "<script>", "Ana@"})
        void rechaza_nombres_invalidos(String nombre) {
            assertTrue(ValidacionPaciente.validar(formulario("nombres", nombre), HOY).containsKey("nombres"));
        }

        @Test
        @DisplayName("rechaza apellidos de más de 80 caracteres")
        void rechaza_apellidos_largos() {
            String largo = "a".repeat(81);

            assertTrue(ValidacionPaciente.validar(formulario("apellidos", largo), HOY).containsKey("apellidos"));
        }
    }

    @Nested
    @DisplayName("Celular y correo")
    class Contacto {

        @ParameterizedTest(name = "rechaza el celular \"{0}\"")
        @ValueSource(strings = {"887654321", "98765432", "9876543210", "98765432a"})
        void rechaza_celular_invalido(String celular) {
            assertTrue(ValidacionPaciente.validar(formulario("telefono", celular), HOY).containsKey("telefono"));
        }

        @ParameterizedTest(name = "rechaza el correo \"{0}\"")
        @ValueSource(strings = {"maria", "maria@", "@correo.pe", "maria@correo", "ma ria@correo.pe"})
        void rechaza_correo_invalido(String correo) {
            assertTrue(ValidacionPaciente.validar(formulario("correo", correo), HOY).containsKey("correo"));
        }

        @Test
        @DisplayName("guarda el correo en minúsculas")
        void correo_en_minusculas() {
            assertEquals("maria@correo.pe", formulario("correo", "Maria@Correo.PE").getCorreo());
        }
    }

    @Nested
    @DisplayName("Fecha de nacimiento")
    class FechaNacimiento {

        @Test
        @DisplayName("acepta la fecha de hoy (bebé recién nacido)")
        void acepta_hoy() {
            assertTrue(ValidacionPaciente.validar(formulario("fechaNacimiento", "2026-10-24"), HOY).isEmpty());
        }

        @ParameterizedTest(name = "rechaza \"{0}\"")
        @ValueSource(strings = {"2026-10-25", "1899-12-31", "24/10/1990", "2026-02-30"})
        void rechaza_fechas_invalidas(String fecha) {
            assertTrue(ValidacionPaciente.validar(formulario("fechaNacimiento", fecha), HOY).containsKey("fechaNacimiento"));
        }
    }

    @Test
    @DisplayName("rechaza alergias de más de 250 caracteres")
    void rechaza_alergias_largas() {
        assertTrue(ValidacionPaciente.validar(formulario("alergias", "x".repeat(251)), HOY).containsKey("alergias"));
    }

    @Test
    @DisplayName("informa todos los errores a la vez, no solo el primero")
    void informa_todos_los_errores() {
        FormularioPaciente f = formulario("dni", "1", "nombres", "", "telefono", "123");

        Map<String, String> errores = ValidacionPaciente.validar(f, HOY);

        assertAll(
                () -> assertTrue(errores.containsKey("dni")),
                () -> assertTrue(errores.containsKey("nombres")),
                () -> assertTrue(errores.containsKey("telefono")),
                () -> assertEquals(3, errores.size()));
    }

    @Test
    @DisplayName("al copiar, los opcionales vacíos quedan en null y la fecha se convierte")
    void copiar_convierte_los_datos() {
        Paciente p = new Paciente();

        ValidacionPaciente.copiar(formulario("telefono", "", "correo", ""), p);

        assertAll(
                () -> assertEquals("45128763", p.getDni()),
                () -> assertNull(p.getTelefono()),
                () -> assertNull(p.getCorreo()),
                () -> assertNull(p.getAlergias()),
                () -> assertEquals(LocalDate.of(1990, 3, 14), p.getFechaNacimiento()));
    }

    @Test
    @DisplayName("deja un solo espacio entre palabras")
    void limpia_espacios_internos() {
        assertEquals("María José", formulario("nombres", "  María    José ").getNombres());
    }
}
