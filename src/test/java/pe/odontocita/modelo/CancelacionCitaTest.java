package pe.odontocita.modelo;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Cancelar una cita (RF09)")
class CancelacionCitaTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 17, 9, 5);

    @Test
    @DisplayName("una cita nueva no tiene datos de cancelación")
    void sin_cancelar() {
        Cita cita = new Cita();

        assertAll(
                () -> assertEquals(EstadoCita.PROGRAMADA, cita.getEstado()),
                () -> assertNull(cita.getMotivoCancelacion()),
                () -> assertNull(cita.getCanceladoPor()),
                () -> assertNull(cita.getCanceladoEn()),
                () -> assertEquals("", cita.getCanceladoEnTexto()));
    }

    @Test
    @DisplayName("al cancelar quedan juntos el estado, el motivo, quién y cuándo")
    void cancelar_guarda_los_cuatro_datos() {
        Cita cita = new Cita();
        Usuario recepcion = new Usuario();
        recepcion.setUsername("recepcion");

        cita.cancelar("El paciente viaja", recepcion, AHORA);

        assertAll(
                () -> assertEquals(EstadoCita.CANCELADA, cita.getEstado()),
                () -> assertEquals("El paciente viaja", cita.getMotivoCancelacion()),
                () -> assertSame(recepcion, cita.getCanceladoPor()),
                () -> assertEquals(AHORA, cita.getCanceladoEn()),
                () -> assertEquals("17/11/2026 09:05", cita.getCanceladoEnTexto()));
    }
}
