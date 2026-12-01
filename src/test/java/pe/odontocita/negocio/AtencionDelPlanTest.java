package pe.odontocita.negocio;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.odontocita.dao.CobroPorMetodo;
import pe.odontocita.dao.IngresoTratamiento;
import pe.odontocita.modelo.Atencion;
import pe.odontocita.modelo.MetodoPago;
import pe.odontocita.modelo.Tratamiento;

@DisplayName("Atención dentro de un plan y cuotas en el reporte de ingresos")
class AtencionDelPlanTest {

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

    @Test
    @DisplayName("se valoriza con el precio del plan, no con el de hoy")
    void precio_del_plan() {
        Atencion atencion = new Atencion();

        // El catálogo subió a S/ 180, pero el plan se armó a S/ 150
        ReglasAtencion.aplicar(atencion, Map.of(9, 1), Map.of(9, tratamiento(9, "180.00", true)),
                Map.of(9, new BigDecimal("150.00")));

        assertEquals(0, atencion.getTotal().compareTo(new BigDecimal("150.00")));
    }

    @Test
    @DisplayName("sirve aunque el tratamiento se haya desactivado después de armar el plan")
    void desactivado_despues() {
        Atencion atencion = new Atencion();

        ReglasAtencion.aplicar(atencion, Map.of(9, 1), Map.of(9, tratamiento(9, "150.00", false)),
                Map.of(9, new BigDecimal("150.00")));

        assertEquals(1, atencion.getDetalles().size());
    }

    @Test
    @DisplayName("un tratamiento fuera del plan no entra")
    void fuera_del_plan() {
        Atencion atencion = new Atencion();

        assertThrows(ValidacionException.class, () -> ReglasAtencion.aplicar(atencion, Map.of(5, 1),
                Map.of(5, tratamiento(5, "100.00", true)), Map.of(9, new BigDecimal("150.00"))));
    }

    @Test
    @DisplayName("las cuotas entran al reporte como una fila más, ordenada por monto")
    void cuotas_en_el_reporte() {
        List<IngresoTratamiento> filas = ReporteNegocio.conCuotas(
                List.of(new IngresoTratamiento("Resina simple", 2L, new BigDecimal("240.00"))),
                List.of(new CobroPorMetodo(MetodoPago.EFECTIVO, 2L, new BigDecimal("320.00")),
                        new CobroPorMetodo(MetodoPago.YAPE_PLIN, 1L, new BigDecimal("160.00"))));

        assertAll(
                () -> assertEquals(2, filas.size()),
                () -> assertEquals(ReporteNegocio.FILA_CUOTAS, filas.get(0).tratamiento()),
                () -> assertEquals(3L, filas.get(0).cantidad()),
                () -> assertEquals(0, filas.get(0).monto().compareTo(new BigDecimal("480.00"))));
    }

    @Test
    @DisplayName("sin cuotas cobradas el reporte queda igual")
    void sin_cuotas() {
        List<IngresoTratamiento> antes = List.of(new IngresoTratamiento("Profilaxis", 1L, new BigDecimal("80.00")));

        assertEquals(antes, ReporteNegocio.conCuotas(antes, List.of()));
    }

    @Test
    @DisplayName("por medio de pago se suman los cobros de atenciones y las cuotas")
    void suma_por_medio() {
        List<CobroPorMetodo> total = ReporteNegocio.sumar(
                List.of(new CobroPorMetodo(MetodoPago.EFECTIVO, 1L, new BigDecimal("205.00"))),
                List.of(new CobroPorMetodo(MetodoPago.EFECTIVO, 1L, new BigDecimal("160.00")),
                        new CobroPorMetodo(MetodoPago.TARJETA, 1L, new BigDecimal("160.00"))));

        assertAll(
                () -> assertEquals(2, total.size()),
                () -> assertEquals(new CobroPorMetodo(MetodoPago.EFECTIVO, 2L, new BigDecimal("365.00")), total.get(0)),
                () -> assertEquals(MetodoPago.TARJETA, total.get(1).metodo()));
    }
}
