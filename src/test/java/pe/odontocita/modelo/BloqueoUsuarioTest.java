package pe.odontocita.modelo;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Bloqueo de la cuenta tras 5 contraseñas equivocadas")
class BloqueoUsuarioTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 10, 25, 10, 0);

    private static Usuario conFallos(int fallos) {
        Usuario u = new Usuario();
        for (int i = 0; i < fallos; i++) {
            u.registrarFallo(AHORA);
        }
        return u;
    }

    @Test
    @DisplayName("4 fallos seguidos todavía no bloquean")
    void cuatro_fallos() {
        Usuario u = conFallos(4);

        assertAll(
                () -> assertFalse(u.estaBloqueado(AHORA)),
                () -> assertEquals(4, u.getIntentosFallidos()));
    }

    @Test
    @DisplayName("el 5.º bloquea 15 minutos y el contador vuelve a cero")
    void quinto_fallo_bloquea() {
        Usuario u = conFallos(5);

        assertAll(
                () -> assertTrue(u.estaBloqueado(AHORA)),
                () -> assertTrue(u.estaBloqueado(AHORA.plusMinutes(14))),
                () -> assertEquals(AHORA.plusMinutes(15), u.getBloqueadoHasta()),
                () -> assertEquals(0, u.getIntentosFallidos()));
    }

    @Test
    @DisplayName("pasados los 15 minutos vuelve a poder entrar")
    void se_desbloquea_con_el_tiempo() {
        assertFalse(conFallos(5).estaBloqueado(AHORA.plusMinutes(15)));
    }

    @Test
    @DisplayName("un acceso correcto olvida los fallos anteriores")
    void acceso_correcto_reinicia() {
        Usuario u = conFallos(4);

        u.registrarAcceso(AHORA);
        u.registrarFallo(AHORA);

        assertAll(
                () -> assertEquals(1, u.getIntentosFallidos(), "empieza a contar de nuevo"),
                () -> assertEquals(AHORA, u.getUltimoAcceso()),
                () -> assertFalse(u.estaBloqueado(AHORA)));
    }

    @Test
    @DisplayName("el administrador la desbloquea al restablecer la contraseña")
    void admin_desbloquea() {
        Usuario u = conFallos(5);

        u.desbloquear();

        assertAll(
                () -> assertFalse(u.estaBloqueado(AHORA)),
                () -> assertNull(u.getBloqueadoHasta()),
                () -> assertEquals(0, u.getIntentosFallidos()));
    }
}
