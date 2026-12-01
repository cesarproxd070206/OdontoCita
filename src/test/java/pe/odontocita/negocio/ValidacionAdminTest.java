package pe.odontocita.negocio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Validación de los mantenimientos (RF03–RF06)")
class ValidacionAdminTest {

    /** Formulario con pares campo, valor. */
    private static Formulario f(String... campos) {
        Formulario f = new Formulario();
        for (int i = 0; i < campos.length; i += 2) {
            f.poner(campos[i], campos[i + 1]);
        }
        return f;
    }

    @Nested
    @DisplayName("Tratamientos y precios")
    class Tratamientos {

        @ParameterizedTest(name = "\"{0}\" -> {1}")
        @CsvSource(delimiter = '|', value = {"80|80.00", "80.5|80.50", "80,50|80.50", "0|0.00", "99999.99|99999.99"})
        void acepta_precios(String escrito, String esperado) {
            assertEquals(new BigDecimal(esperado), ValidacionAdmin.precio(escrito));
        }

        @ParameterizedTest(name = "rechaza el precio \"{0}\"")
        @ValueSource(strings = {"", "-1", "80.555", "100000", "ochenta", "1e3"})
        void rechaza_precios(String escrito) {
            assertNull(ValidacionAdmin.precio(escrito));
        }

        @Test
        @DisplayName("un tratamiento con nombre y precio es válido")
        void tratamiento_valido() {
            assertTrue(ValidacionAdmin.tratamiento(f("nombre", "Resina (2 caras)", "precio", "180")).isEmpty());
        }

        @Test
        @DisplayName("nombre de un solo carácter o con símbolos raros no")
        void tratamiento_nombre_invalido() {
            assertTrue(ValidacionAdmin.tratamiento(f("nombre", "X", "precio", "10")).containsKey("nombre"));
            assertTrue(ValidacionAdmin.tratamiento(f("nombre", "<b>Resina</b>", "precio", "10")).containsKey("nombre"));
        }
    }

    @Nested
    @DisplayName("Odontólogos")
    class Odontologos {

        @ParameterizedTest(name = "\"{0}\" se guarda como {1}")
        @CsvSource({"COP-21458, COP-21458", "21458, COP-21458", "cop 21458, COP-21458", "cop-021458, COP-021458"})
        void normaliza_la_colegiatura(String escrito, String esperado) {
            assertEquals(esperado, ValidacionAdmin.cop(escrito));
        }

        @Test
        @DisplayName("al registrar uno nuevo también se valida su cuenta")
        void nuevo_valida_la_cuenta() {
            Formulario nuevo = f("nombres", "Ana", "apellidos", "Ruiz", "cop", "12345", "especialidad", "1",
                    "username", "Dra Ruiz", "clave", "corta", "confirmar", "corta");

            var errores = ValidacionAdmin.odontologo(nuevo);

            assertTrue(errores.containsKey("username"));
            assertTrue(errores.containsKey("clave"));
        }

        @Test
        @DisplayName("al editar no se pide usuario ni contraseña")
        void editar_no_pide_cuenta() {
            Formulario editar = f("id", "3", "nombres", "Ana", "apellidos", "Ruiz", "cop", "12345", "especialidad", "1");

            assertTrue(ValidacionAdmin.odontologo(editar).isEmpty());
        }
    }

    @Nested
    @DisplayName("Usuarios y contraseñas")
    class Usuarios {

        @ParameterizedTest(name = "rechaza la contraseña \"{0}\"")
        @ValueSource(strings = {"", "corta1", "solotexto", "12345678"})
        void rechaza_claves_debiles(String clave) {
            assertTrue(ValidacionAdmin.clave(f("clave", clave, "confirmar", clave)).containsKey("clave"));
        }

        @Test
        @DisplayName("una contraseña de 8 con letras y números es válida")
        void acepta_clave_buena() {
            assertTrue(ValidacionAdmin.clave(f("clave", "Clinica2026", "confirmar", "Clinica2026")).isEmpty());
        }

        @Test
        @DisplayName("si las dos contraseñas no coinciden se marca la confirmación")
        void confirmacion_distinta() {
            assertTrue(ValidacionAdmin.clave(f("clave", "Clinica2026", "confirmar", "Clinica2025")).containsKey("confirmar"));
        }

        @Test
        @DisplayName("desde Usuarios no se crean cuentas de odontólogo")
        void rol_odontologo_no() {
            Formulario nuevo = f("rol", "ODONTOLOGO", "username", "nuevo.doc", "clave", "Clinica2026", "confirmar", "Clinica2026");

            assertTrue(ValidacionAdmin.usuario(nuevo).containsKey("rol"));
        }

        @ParameterizedTest(name = "rechaza el usuario \"{0}\"")
        @ValueSource(strings = {"ana", "con espacio", "ñandú", "a@b"})
        void rechaza_usuarios_invalidos(String username) {
            Formulario nuevo = f("rol", "RECEPCION", "username", username, "clave", "Clinica2026", "confirmar", "Clinica2026");

            assertTrue(ValidacionAdmin.usuario(nuevo).containsKey("username"));
        }
    }

    @Nested
    @DisplayName("Nombre de la persona de una cuenta")
    class NombreDeLaCuenta {

        @ParameterizedTest(name = "rechaza el nombre \"{0}\"")
        @ValueSource(strings = {"", "Al", "Ana 2", "ana@clinica", "<b>Ana</b>"})
        void rechaza_nombres_invalidos(String nombre) {
            assertTrue(ValidacionAdmin.nombreCompleto(f("nombreCompleto", nombre)).containsKey("nombreCompleto"));
        }

        @ParameterizedTest(name = "acepta el nombre \"{0}\"")
        @ValueSource(strings = {"Ana", "Milagros Torres Peña", "María José O'Brien-Núñez", "Jorge A. Salazar"})
        void acepta_nombres_reales(String nombre) {
            assertTrue(ValidacionAdmin.nombreCompleto(f("nombreCompleto", nombre)).isEmpty());
        }

        @Test
        @DisplayName("un nombre de más de 120 letras no entra en la columna")
        void rechaza_nombre_largo() {
            String largo = "a".repeat(121);

            assertTrue(ValidacionAdmin.nombreCompleto(f("nombreCompleto", largo)).containsKey("nombreCompleto"));
        }

        @Test
        @DisplayName("un usuario nuevo sin nombre no se crea")
        void usuario_nuevo_exige_nombre() {
            Formulario nuevo = f("rol", "RECEPCION", "username", "caja.tarde", "clave", "Clinica2026", "confirmar", "Clinica2026");

            assertTrue(ValidacionAdmin.usuario(nuevo).containsKey("nombreCompleto"));
        }

        @Test
        @DisplayName("un usuario nuevo con todos sus datos es válido")
        void usuario_nuevo_completo() {
            Formulario nuevo = f("nombreCompleto", "Rosa Díaz Vera", "rol", "RECEPCION", "username", "caja.tarde",
                    "clave", "Clinica2026", "confirmar", "Clinica2026");

            assertTrue(ValidacionAdmin.usuario(nuevo).isEmpty());
        }
    }

    @Nested
    @DisplayName("Horarios (RN02)")
    class Horarios {

        @Test
        @DisplayName("un intervalo normal es válido")
        void horario_valido() {
            assertTrue(ValidacionAdmin.horario(f("dia", "1", "inicio", "08:00", "fin", "13:00")).isEmpty());
        }

        @ParameterizedTest(name = "{0}–{1} no es válido")
        @CsvSource({"13:00, 08:00", "08:00, 08:00", "08:00, 08:15", "05:00, 09:00", "20:00, 23:00", "8am, 13:00"})
        void rechaza_intervalos(String inicio, String fin) {
            assertFalse(ValidacionAdmin.horario(f("dia", "1", "inicio", inicio, "fin", fin)).isEmpty());
        }

        @Test
        @DisplayName("el día debe ser de 1 (lunes) a 7 (domingo)")
        void dia_invalido() {
            assertTrue(ValidacionAdmin.horario(f("dia", "8", "inicio", "08:00", "fin", "13:00")).containsKey("dia"));
        }

        @ParameterizedTest(name = "{0}–{1} y {2}–{3}: se cruzan = {4}")
        @CsvSource({
            "08:00, 13:00, 12:00, 14:00, true",   // se solapan
            "08:00, 13:00, 09:00, 10:00, true",   // uno dentro de otro
            "08:00, 13:00, 13:00, 18:00, false",  // contiguos: no se cruzan
            "08:00, 10:00, 15:00, 19:00, false"   // separados
        })
        void cruce_de_intervalos(String i1, String f1, String i2, String f2, boolean esperado) {
            assertEquals(esperado, ValidacionAdmin.seCruzan(LocalTime.parse(i1), LocalTime.parse(f1),
                    LocalTime.parse(i2), LocalTime.parse(f2)));
        }
    }
}
