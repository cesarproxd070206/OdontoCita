package pe.odontocita.negocio;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import pe.odontocita.modelo.CuotaPlan;
import pe.odontocita.modelo.PlanTratamiento;
import pe.odontocita.modelo.Tratamiento;

@DisplayName("Plan de tratamiento: reglas")
class ReglasPlanTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 18);

    private static FormularioPlan formulario(String cuotas, String primera, String... filas) {
        Map<String, String[]> p = new java.util.HashMap<>();
        p.put("paciente", new String[] {"1"});
        p.put("cuotas", new String[] {cuotas});
        p.put("primeraCuota", new String[] {primera});
        String[] tratamientos = new String[filas.length / 2];
        String[] cantidades = new String[filas.length / 2];
        for (int i = 0; i < filas.length; i += 2) {
            tratamientos[i / 2] = filas[i];
            cantidades[i / 2] = filas[i + 1];
        }
        p.put("tratamiento", tratamientos);
        p.put("cantidad", cantidades);
        return FormularioPlan.desde(p);
    }

    private static Tratamiento tratamiento(int id, String nombre, String precio, boolean activo) {
        Tratamiento t = new Tratamiento();
        t.setNombre(nombre);
        t.setPrecio(new BigDecimal(precio));
        t.setActivo(activo);
        try {
            var campo = Tratamiento.class.getDeclaredField("id");
            campo.setAccessible(true);
            campo.set(t, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return t;
    }

    @Nested
    @DisplayName("Formulario")
    class Formulario_ {

        @Test
        @DisplayName("12 cuotas desde hoy con un tratamiento es válido")
        void valido() {
            assertTrue(ReglasPlan.validar(formulario("12", "2026-11-18", "9", "12"), HOY).isEmpty());
        }

        @ParameterizedTest(name = "rechaza {0} cuotas")
        @ValueSource(strings = {"", "0", "25", "abc", "-1", "1.5"})
        void cuotas_invalidas(String cuotas) {
            assertTrue(ReglasPlan.validar(formulario(cuotas, "2026-11-18", "9", "1"), HOY).containsKey("cuotas"));
        }

        @ParameterizedTest(name = "rechaza la primera cuota del {0}")
        @ValueSource(strings = {"2026-11-17", "2027-01-18", "18/11/2026", ""})
        void primera_cuota_fuera_de_rango(String fecha) {
            assertTrue(ReglasPlan.validar(formulario("1", fecha, "9", "1"), HOY).containsKey("primeraCuota"));
        }

        @Test
        @DisplayName("la primera cuota puede vencer justo dentro de 60 días")
        void primera_cuota_limite() {
            assertTrue(ReglasPlan.validar(formulario("1", "2027-01-17", "9", "1"), HOY).isEmpty());
        }

        @Test
        @DisplayName("sin tratamientos no hay plan")
        void sin_filas() {
            assertTrue(ReglasPlan.validar(formulario("1", "2026-11-18"), HOY).containsKey("filas"));
        }
    }

    @Nested
    @DisplayName("Cuotas")
    class Cuotas {

        @Test
        @DisplayName("S/ 1,920 en 12 cuotas: 12 de S/ 160, una por mes")
        void exactas() {
            List<CuotaPlan> cuotas = ReglasPlan.cuotas(new BigDecimal("1920.00"), 12, LocalDate.of(2026, 10, 9));

            assertAll(
                    () -> assertEquals(12, cuotas.size()),
                    () -> assertTrue(cuotas.stream().allMatch(c -> c.getMonto().compareTo(new BigDecimal("160.00")) == 0)),
                    () -> assertEquals(LocalDate.of(2026, 10, 9), cuotas.get(0).getVence()),
                    () -> assertEquals(LocalDate.of(2027, 9, 9), cuotas.get(11).getVence()),
                    () -> assertEquals(12, cuotas.get(11).getNumero()));
        }

        @ParameterizedTest(name = "S/ {0} en {1}: cuotas de {2} y la última de {3}")
        @CsvSource({
            "100.00, 3, 33.33, 33.34",
            "200.00, 3, 66.66, 66.68",
            "50.00, 1, 50.00, 50.00",
            "0.24, 24, 0.01, 0.01",
        })
        void la_ultima_lleva_lo_que_falta(String total, int n, String base, String ultima) {
            List<CuotaPlan> cuotas = ReglasPlan.cuotas(new BigDecimal(total), n, HOY);
            BigDecimal suma = cuotas.stream().map(CuotaPlan::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);

            assertAll(
                    () -> assertEquals(new BigDecimal(base), cuotas.get(0).getMonto()),
                    () -> assertEquals(new BigDecimal(ultima), cuotas.get(n - 1).getMonto()),
                    () -> assertEquals(0, suma.compareTo(new BigDecimal(total)), "la suma de las cuotas es el total"));
        }

        @Test
        @DisplayName("del 31 de enero, la segunda cuota vence el último día de febrero")
        void fin_de_mes() {
            List<CuotaPlan> cuotas = ReglasPlan.cuotas(new BigDecimal("300.00"), 3, LocalDate.of(2027, 1, 31));

            assertAll(
                    () -> assertEquals(LocalDate.of(2027, 2, 28), cuotas.get(1).getVence()),
                    () -> assertEquals(LocalDate.of(2027, 3, 31), cuotas.get(2).getVence()));
        }

        @Test
        @DisplayName("si el total no alcanza un céntimo por cuota, se pide usar menos cuotas")
        void total_muy_pequeno() {
            ValidacionException e = assertThrows(ValidacionException.class,
                    () -> ReglasPlan.cuotas(new BigDecimal("0.10"), 24, HOY));

            assertTrue(e.getErrores().containsKey("cuotas"));
        }
    }

    @Nested
    @DisplayName("Tratamientos del plan")
    class Tratamientos {

        @Test
        @DisplayName("guarda el precio de hoy y calcula el total")
        void total() {
            PlanTratamiento plan = new PlanTratamiento();
            ReglasPlan.aplicar(plan, Map.of(1, 1, 9, 12),
                    Map.of(1, tratamiento(1, "Consulta", "50.00", true), 9, tratamiento(9, "Control de ortodoncia", "150.00", true)));

            assertAll(
                    () -> assertEquals(2, plan.getDetalles().size()),
                    () -> assertEquals(0, plan.getTotal().compareTo(new BigDecimal("1850.00"))));
        }

        @Test
        @DisplayName("no acepta un tratamiento desactivado")
        void desactivado() {
            PlanTratamiento plan = new PlanTratamiento();

            assertThrows(ValidacionException.class, () ->
                    ReglasPlan.aplicar(plan, Map.of(1, 1), Map.of(1, tratamiento(1, "Consulta", "50.00", false))));
        }

        @Test
        @DisplayName("un plan de S/ 0 no se crea")
        void total_cero() {
            PlanTratamiento plan = new PlanTratamiento();

            assertThrows(ValidacionException.class, () ->
                    ReglasPlan.aplicar(plan, Map.of(1, 1), Map.of(1, tratamiento(1, "Revisión gratis", "0.00", true))));
        }
    }

    @Nested
    @DisplayName("Atención dentro del plan")
    class AtencionDelPlan {

        private final Map<Integer, Integer> planificado = Map.of(9, 12, 6, 2);
        private final Map<Integer, String> nombres = Map.of(9, "Control de ortodoncia", 6, "Radiografía periapical");

        @Test
        @DisplayName("un control más cuando ya se hicieron 11 de 12 está bien")
        void queda_uno() {
            assertNull(ReglasPlan.revisarAtencion(planificado, Map.of(9, 11), Map.of(9, 1), nombres));
        }

        @Test
        @DisplayName("no deja pasar de lo presupuestado y dice cuánto queda")
        void excede() {
            String problema = ReglasPlan.revisarAtencion(planificado, Map.of(6, 1), Map.of(6, 2), nombres);

            assertAll(
                    () -> assertTrue(problema.contains("quedan 1"), problema),
                    () -> assertTrue(problema.contains("Radiografía periapical"), problema));
        }

        @Test
        @DisplayName("un tratamiento que no está en el plan no entra")
        void fuera_del_plan() {
            String problema = ReglasPlan.revisarAtencion(planificado, Map.of(), Map.of(5, 1), nombres);

            assertTrue(problema.contains("no está en el plan"), problema);
        }

        @Test
        @DisplayName("lo que queda nunca es negativo")
        void restante() {
            assertEquals(Map.of(9, 0, 6, 2), ReglasPlan.restante(planificado, Map.of(9, 12)));
        }
    }
}
