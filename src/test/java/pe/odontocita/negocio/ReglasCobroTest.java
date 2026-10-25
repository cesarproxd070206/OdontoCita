package pe.odontocita.negocio;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import pe.odontocita.modelo.MetodoPago;

@DisplayName("Reglas del cobro (RN08)")
class ReglasCobroTest {

    private static Formulario cobro(String metodo, String referencia) {
        return new Formulario().poner("atencion", "7").poner("metodo", metodo)
                .poner("referencia", referencia).poner("monto", "290.00");
    }

    @Test
    @DisplayName("en efectivo no pide número de operación")
    void efectivo_sin_referencia() {
        assertTrue(ReglasCobro.validar(cobro("EFECTIVO", "")).isEmpty());
    }

    @ParameterizedTest(name = "{0} exige el número de operación")
    @EnumSource(value = MetodoPago.class, names = {"YAPE_PLIN", "TARJETA"})
    void electronico_exige_referencia(MetodoPago metodo) {
        assertAll(
                () -> assertTrue(ReglasCobro.validar(cobro(metodo.name(), "")).containsKey("referencia")),
                () -> assertTrue(ReglasCobro.validar(cobro(metodo.name(), "00123456")).isEmpty()));
    }

    @ParameterizedTest(name = "número de operación ''{0}'' no es válido")
    @ValueSource(strings = {"123", "<b>1234</b>", "1234 5678", "1234567890123456789012345678901"})
    void referencia_invalida(String referencia) {
        assertTrue(ReglasCobro.validar(cobro("YAPE_PLIN", referencia)).containsKey("referencia"));
    }

    @ParameterizedTest(name = "medio ''{0}'' no existe")
    @ValueSource(strings = {"", "BITCOIN", "efectivo"})
    void metodo_invalido(String metodo) {
        assertTrue(ReglasCobro.validar(cobro(metodo, "")).containsKey("metodo"));
    }

    @Test
    @DisplayName("sin monto (formulario incompleto) no se cobra")
    void sin_monto() {
        assertTrue(ReglasCobro.validar(cobro("EFECTIVO", "").poner("monto", "")).containsKey("general"));
    }

    @Test
    @DisplayName("el monto acepta totales mayores que el tope de un precio de catálogo, pero no '1e3'")
    void monto() {
        assertAll(
                () -> assertEquals(new BigDecimal("150000.00"), ReglasCobro.monto("150000.00")),
                () -> assertEquals(new BigDecimal("290"), ReglasCobro.monto("290")),
                () -> assertNull(ReglasCobro.monto("1e3")),
                () -> assertNull(ReglasCobro.monto("123456789.00")),
                () -> assertNull(ReglasCobro.monto("-5")));
    }

    @Test
    @DisplayName("en efectivo se ignora el número de operación que se haya escrito")
    void referencia_solo_si_corresponde() {
        assertAll(
                () -> assertNull(ReglasCobro.referencia(MetodoPago.EFECTIVO, "9999")),
                () -> assertEquals("9999", ReglasCobro.referencia(MetodoPago.TARJETA, "9999")));
    }

    @Test
    @DisplayName("solo se cobra el total exacto: 290 = 290.00, pero no 280 ni nada (RN08, T09)")
    void monto_es_el_total() {
        BigDecimal total = new BigDecimal("290.00");
        assertAll(
                () -> assertTrue(ReglasCobro.montoEsElTotal(new BigDecimal("290"), total)),
                () -> assertFalse(ReglasCobro.montoEsElTotal(new BigDecimal("280.00"), total)),
                () -> assertFalse(ReglasCobro.montoEsElTotal(null, total)));
    }
}
