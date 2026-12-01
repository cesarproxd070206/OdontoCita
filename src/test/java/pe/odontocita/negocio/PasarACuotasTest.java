package pe.odontocita.negocio;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pe.odontocita.modelo.Atencion;
import pe.odontocita.modelo.Cita;
import pe.odontocita.modelo.CuotaPlan;
import pe.odontocita.modelo.Odontologo;
import pe.odontocita.modelo.Paciente;
import pe.odontocita.modelo.PlanTratamiento;
import pe.odontocita.modelo.Tratamiento;

@DisplayName("RN18: pasar a cuotas una atención por cobrar")
class PasarACuotasTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 18);

    private static Tratamiento tratamiento(int id, String precio, boolean activo) {
        Tratamiento t = new Tratamiento();
        t.setNombre("Tratamiento " + id);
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

    /** Atención de S/ 400: profilaxis (80) + resina compuesta × 2 (160 c/u). */
    private static Atencion atencion() {
        Cita cita = new Cita();
        cita.setPaciente(new Paciente());
        cita.setOdontologo(new Odontologo());
        Atencion a = new Atencion();
        a.setCita(cita);
        Map<Integer, Integer> cantidades = new LinkedHashMap<>();
        cantidades.put(2, 1);
        cantidades.put(4, 2);
        ReglasAtencion.aplicar(a, cantidades, Map.of(2, tratamiento(2, "80.00", true), 4, tratamiento(4, "160.00", true)));
        return a;
    }

    @Test
    @DisplayName("el plan copia los tratamientos, cantidades y precios, y el total es el de la atención")
    void copia_la_atencion() {
        Atencion a = atencion();

        PlanTratamiento plan = ReglasPlan.desdeAtencion(a, 3, HOY);

        assertAll(
                () -> assertEquals(2, plan.getDetalles().size()),
                () -> assertEquals(0, plan.getTotal().compareTo(a.getTotal())),
                () -> assertEquals(2, plan.getDetalles().get(1).getCantidad()),
                () -> assertEquals(0, plan.getDetalles().get(1).getPrecioUnitario().compareTo(new BigDecimal("160.00"))),
                () -> assertSame(a.getCita().getPaciente(), plan.getPaciente()),
                () -> assertSame(a.getCita().getOdontologo(), plan.getOdontologo()));
    }

    @Test
    @DisplayName("S/ 400 en 3 cuotas: 133.33, 133.33 y 133.34, la primera hoy")
    void reparte_las_cuotas() {
        PlanTratamiento plan = ReglasPlan.desdeAtencion(atencion(), 3, HOY);
        BigDecimal suma = plan.getCuotas().stream().map(CuotaPlan::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);

        assertAll(
                () -> assertEquals(3, plan.getNumeroCuotas()),
                () -> assertEquals(new BigDecimal("133.33"), plan.getCuotas().get(0).getMonto()),
                () -> assertEquals(new BigDecimal("133.34"), plan.getCuotas().get(2).getMonto()),
                () -> assertEquals(0, suma.compareTo(new BigDecimal("400.00"))),
                () -> assertEquals(HOY, plan.getCuotas().get(0).getVence()),
                () -> assertTrue(plan.isVigente()));
    }

    @Test
    @DisplayName("guarda el precio de la atención aunque el catálogo haya cambiado después")
    void respeta_el_precio_de_la_atencion() {
        Atencion a = atencion();
        a.getDetalles().get(0).getTratamiento().setPrecio(new BigDecimal("999.00"));

        PlanTratamiento plan = ReglasPlan.desdeAtencion(a, 2, HOY);

        assertEquals(0, plan.getDetalles().get(0).getPrecioUnitario().compareTo(new BigDecimal("80.00")));
    }

    @Test
    @DisplayName("una vez pasada a cuotas, la atención queda cubierta y ya no se cobra aparte")
    void la_atencion_queda_cubierta() {
        Atencion a = atencion();
        PlanTratamiento plan = ReglasPlan.desdeAtencion(a, 2, HOY);

        a.cubrirCon(plan);

        assertAll(
                () -> assertTrue(a.isCubierta()),
                () -> assertFalse(a.isPendiente()),
                () -> assertSame(plan, a.getPlan()));
    }

    @ParameterizedTest(name = "desde una atención no se aceptan {0} cuotas")
    @ValueSource(strings = {"1", "0", "25", "", "dos"})
    void minimo_dos_cuotas(String cuotas) {
        Map<String, String> errores = new LinkedHashMap<>();

        ReglasPlan.validarCuotas(cuotas, HOY.toString(), HOY, ReglasPlan.MIN_CUOTAS_DESDE_ATENCION, errores);

        assertTrue(errores.containsKey("cuotas"), errores.toString());
    }

    @Test
    @DisplayName("2 cuotas desde hoy es válido")
    void dos_cuotas_validas() {
        Map<String, String> errores = new LinkedHashMap<>();

        ReglasPlan.validarCuotas("2", HOY.toString(), HOY, ReglasPlan.MIN_CUOTAS_DESDE_ATENCION, errores);

        assertTrue(errores.isEmpty(), errores.toString());
    }
}
