package pe.odontocita.modelo;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Plan de tratamiento: saldo, cuotas y estado")
class PlanTratamientoTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 18);
    private static final LocalDateTime AHORA = HOY.atTime(10, 0);

    /** Plan de S/ 300 en 3 cuotas de S/ 100 que vencen el 1 de octubre, noviembre y diciembre. */
    private static PlanTratamiento plan() {
        PlanTratamiento plan = new PlanTratamiento();
        plan.setNumeroCuotas(3);
        DetallePlan d = new DetallePlan();
        d.setCantidad(3);
        d.setPrecioUnitario(new BigDecimal("100.00"));
        plan.agregarDetalle(d);
        plan.recalcularTotal();
        for (int i = 1; i <= 3; i++) {
            plan.agregarCuota(new CuotaPlan(i, LocalDate.of(2026, 9 + i, 1), new BigDecimal("100.00")));
        }
        return plan;
    }

    @Test
    @DisplayName("sin cobros: todo es saldo y la próxima es la cuota 1, ya vencida")
    void sin_cobros() {
        PlanTratamiento plan = plan();

        assertAll(
                () -> assertEquals(0, plan.getSaldo().compareTo(new BigDecimal("300.00"))),
                () -> assertEquals(0, plan.getCuotasPagadas()),
                () -> assertEquals(1, plan.getSiguienteCuota().getNumero()),
                () -> assertTrue(plan.tieneCuotaVencidaEl(HOY)),
                () -> assertTrue(plan.isVigente()));
    }

    @Test
    @DisplayName("al cobrar la cuota 1 baja el saldo y la próxima es la 2")
    void una_cobrada() {
        PlanTratamiento plan = plan();
        plan.getSiguienteCuota().pagar(MetodoPago.EFECTIVO, null, new Usuario(), AHORA);
        plan.actualizarEstado();

        assertAll(
                () -> assertEquals(0, plan.getPagado().compareTo(new BigDecimal("100.00"))),
                () -> assertEquals(0, plan.getSaldo().compareTo(new BigDecimal("200.00"))),
                () -> assertEquals(2, plan.getSiguienteCuota().getNumero()),
                () -> assertTrue(plan.isVigente()));
    }

    @Test
    @DisplayName("al cobrar la última cuota el plan queda PAGADO")
    void todas_cobradas() {
        PlanTratamiento plan = plan();
        for (CuotaPlan c : plan.getCuotas()) {
            c.pagar(MetodoPago.YAPE_PLIN, "00012345", new Usuario(), AHORA);
        }
        plan.actualizarEstado();

        assertAll(
                () -> assertEquals(EstadoPlan.PAGADO, plan.getEstado()),
                () -> assertEquals(0, plan.getSaldo().signum()),
                () -> assertNull(plan.getSiguienteCuota()),
                () -> assertFalse(plan.tieneCuotaVencidaEl(HOY)));
    }

    @Test
    @DisplayName("una cuota que vence hoy todavía no está vencida")
    void vence_hoy() {
        CuotaPlan cuota = new CuotaPlan(1, HOY, new BigDecimal("10.00"));

        assertFalse(cuota.isVencidaEl(HOY));
    }

    @Test
    @DisplayName("al anular quedan juntos el estado, el motivo, quién y cuándo")
    void anular() {
        PlanTratamiento plan = plan();
        Usuario quien = new Usuario();

        plan.anular("El paciente se muda", quien, AHORA);

        assertAll(
                () -> assertTrue(plan.isAnulado()),
                () -> assertEquals("El paciente se muda", plan.getMotivoAnulacion()),
                () -> assertSame(quien, plan.getAnuladoPor()),
                () -> assertEquals(AHORA, plan.getAnuladoEn()));
    }

    @Test
    @DisplayName("una atención cubierta por el plan no se cobra, pero se puede corregir")
    void atencion_cubierta() {
        Atencion atencion = new Atencion();
        atencion.cubrirCon(plan());

        assertAll(
                () -> assertEquals(EstadoPago.CUBIERTA, atencion.getEstadoPago()),
                () -> assertFalse(atencion.isPendiente()),
                () -> assertTrue(atencion.isCorregible()),
                () -> assertTrue(atencion.isCubierta()));
    }
}
