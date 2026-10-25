package pe.odontocita.negocio;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pe.odontocita.modelo.Atencion;
import pe.odontocita.modelo.DetalleAtencion;
import pe.odontocita.modelo.Tratamiento;

@DisplayName("Reglas de la atención (RN06, RN07, prueba T02)")
class ReglasAtencionTest {

    /** Formulario como lo manda el navegador: dos listas paralelas, tratamiento y cantidad. */
    private static FormularioAtencion formulario(String[] tratamientos, String[] cantidades) {
        Map<String, String[]> p = new HashMap<>();
        p.put("cita", new String[]{"7"});
        p.put("tratamiento", tratamientos);
        p.put("cantidad", cantidades);
        return FormularioAtencion.desde(p);
    }

    /** Un tratamiento con el id que le daría la base (en las pruebas no hay base: se pone a mano). */
    private static Tratamiento tratamiento(int id, String precio, boolean activo) {
        Tratamiento t = new Tratamiento();
        t.setNombre("T" + id);
        t.setPrecio(new BigDecimal(precio));
        t.setActivo(activo);
        try {
            Field campo = Tratamiento.class.getDeclaredField("id");
            campo.setAccessible(true);
            campo.set(t, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return t;
    }

    private static Map<Integer, Integer> cantidades(int... pares) {
        Map<Integer, Integer> m = new LinkedHashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            m.put(pares[i], pares[i + 1]);
        }
        return m;
    }

    private final Tratamiento consulta = tratamiento(1, "50.00", true);
    private final Tratamiento profilaxis = tratamiento(2, "80.00", true);
    private final Tratamiento resina = tratamiento(3, "120.00", true);
    private final Tratamiento control = tratamiento(4, "0.00", true);
    private final Tratamiento viejo = tratamiento(5, "30.00", false);
    private final Map<Integer, Tratamiento> catalogo = Map.of(1, consulta, 2, profilaxis, 3, resina, 4, control, 5, viejo);

    @Nested
    @DisplayName("Lectura y validación del formulario")
    class Formulario_ {

        @Test
        @DisplayName("las filas sin tratamiento elegido se ignoran")
        void ignora_filas_vacias() {
            FormularioAtencion f = formulario(new String[]{"1", "", "2"}, new String[]{"1", "1", "2"});

            assertAll(
                    () -> assertEquals(2, f.getFilas().size()),
                    () -> assertEquals("2", f.getFilas().get(1).getTratamiento()),
                    () -> assertEquals("2", f.getFilas().get(1).getCantidad()));
        }

        @Test
        @DisplayName("sin ninguna fila: pide al menos un tratamiento")
        void sin_filas() {
            FormularioAtencion f = formulario(new String[]{""}, new String[]{"1"});

            assertEquals("Agrega al menos un tratamiento.", ReglasAtencion.validar(f).get("filas"));
        }

        @ParameterizedTest(name = "cantidad ''{0}'' no es válida")
        @ValueSource(strings = {"", "0", "33", "-1", "1.5", "dos", "100"})
        void cantidad_invalida(String cantidad) {
            FormularioAtencion f = formulario(new String[]{"1", "2"}, new String[]{"1", cantidad});

            assertTrue(ReglasAtencion.validar(f).get("filas").startsWith("Revisa la fila 2:"));
        }

        @Test
        @DisplayName("un tratamiento que no es un número se rechaza")
        void tratamiento_invalido() {
            FormularioAtencion f = formulario(new String[]{"x"}, new String[]{"1"});

            assertTrue(ReglasAtencion.validar(f).containsKey("filas"));
        }

        @Test
        @DisplayName("el tratamiento repetido se suma en una sola línea")
        void repetidos_se_suman() {
            FormularioAtencion f = formulario(new String[]{"3", "1", "3"}, new String[]{"2", "1", "1"});

            assertAll(
                    () -> assertTrue(ReglasAtencion.validar(f).isEmpty()),
                    () -> assertEquals(cantidades(3, 3, 1, 1), ReglasAtencion.cantidades(f)));
        }

        @Test
        @DisplayName("la suma de repetidos tampoco pasa de 32")
        void repetidos_mas_de_32() {
            FormularioAtencion f = formulario(new String[]{"3", "3"}, new String[]{"20", "13"});

            assertTrue(ReglasAtencion.validar(f).get("filas").contains("no puede pasar de 32"));
        }

        @Test
        @DisplayName("observaciones de más de 500 caracteres")
        void observaciones_largas() {
            Map<String, String[]> p = new HashMap<>();
            p.put("tratamiento", new String[]{"1"});
            p.put("cantidad", new String[]{"1"});
            p.put("observaciones", new String[]{"x".repeat(501)});

            assertTrue(ReglasAtencion.validar(FormularioAtencion.desde(p)).containsKey("observaciones"));
        }
    }

    @Nested
    @DisplayName("Registrar: armar los detalles (T02)")
    class Registrar {

        @Test
        @DisplayName("dos tratamientos: dos detalles con el precio del catálogo y el total correcto")
        void dos_tratamientos() {
            Atencion a = new Atencion();

            ReglasAtencion.aplicar(a, cantidades(1, 1, 3, 2), catalogo);

            assertAll(
                    () -> assertEquals(2, a.getDetalles().size()),
                    () -> assertEquals(new BigDecimal("50.00"), a.getDetalles().get(0).getPrecioUnitario()),
                    () -> assertEquals(2, a.getDetalles().get(1).getCantidad()),
                    () -> assertSame(a, a.getDetalles().get(0).getAtencion(), "cada detalle apunta a su atención"),
                    () -> assertEquals(new BigDecimal("290.00"), a.getTotal()));
        }

        @Test
        @DisplayName("un tratamiento desactivado no se puede agregar")
        void desactivado() {
            ValidacionException e = assertThrows(ValidacionException.class,
                    () -> ReglasAtencion.aplicar(new Atencion(), cantidades(5, 1), catalogo));

            assertTrue(e.getErrores().get("filas").contains("ya no está disponible"));
        }

        @Test
        @DisplayName("un tratamiento que no existe no se puede agregar")
        void inexistente() {
            assertThrows(ValidacionException.class, () -> ReglasAtencion.aplicar(new Atencion(), cantidades(99, 1), catalogo));
        }

        @Test
        @DisplayName("total cero no se acepta (RN07)")
        void total_cero() {
            ValidacionException e = assertThrows(ValidacionException.class,
                    () -> ReglasAtencion.aplicar(new Atencion(), cantidades(4, 1), catalogo));

            assertTrue(e.getErrores().get("filas").contains("mayor que cero"));
        }
    }

    @Nested
    @DisplayName("Corregir: cambiar los detalles en el sitio (T5)")
    class Corregir {

        /** Atención ya guardada: consulta x1 y profilaxis x1 (230 en total con la resina que se agregará). */
        private Atencion guardada() {
            Atencion a = new Atencion();
            ReglasAtencion.aplicar(a, cantidades(1, 1, 2, 1), catalogo);
            return a;
        }

        @Test
        @DisplayName("el detalle que sigue conserva su precio aunque el catálogo haya subido (RN06)")
        void conserva_precio() {
            Atencion a = guardada();
            DetalleAtencion detalleConsulta = a.getDetalles().get(0);
            consulta.setPrecio(new BigDecimal("70.00"));  // subió después de registrar

            ReglasAtencion.aplicar(a, cantidades(1, 2, 2, 1), catalogo);

            assertAll(
                    () -> assertSame(detalleConsulta, a.getDetalles().get(0), "es el mismo detalle, no uno nuevo"),
                    () -> assertEquals(new BigDecimal("50.00"), detalleConsulta.getPrecioUnitario()),
                    () -> assertEquals(2, detalleConsulta.getCantidad()),
                    () -> assertEquals(new BigDecimal("180.00"), a.getTotal()));
        }

        @Test
        @DisplayName("el que ya no está se quita y el nuevo entra con el precio de hoy")
        void quita_y_agrega() {
            Atencion a = guardada();

            ReglasAtencion.aplicar(a, cantidades(1, 1, 3, 1), catalogo);

            assertAll(
                    () -> assertEquals(List.of(consulta, resina), a.getDetalles().stream().map(DetalleAtencion::getTratamiento).toList()),
                    () -> assertEquals(new BigDecimal("170.00"), a.getTotal()));
        }

        @Test
        @DisplayName("un tratamiento que ya tenía puede quedarse aunque hoy esté desactivado")
        void desactivado_que_ya_estaba() {
            Atencion a = new Atencion();
            Map<Integer, Tratamiento> antes = new HashMap<>(catalogo);
            Tratamiento activoEntonces = tratamiento(6, "40.00", true);
            antes.put(6, activoEntonces);
            ReglasAtencion.aplicar(a, cantidades(6, 1), antes);
            activoEntonces.setActivo(false);  // lo desactivan después

            ReglasAtencion.aplicar(a, cantidades(6, 2), antes);

            assertEquals(new BigDecimal("80.00"), a.getTotal());
        }
    }
}
