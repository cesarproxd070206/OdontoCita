package pe.odontocita.negocio;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import pe.odontocita.modelo.Cita;
import pe.odontocita.modelo.EstadoCita;
import pe.odontocita.modelo.HorarioOdontologo;

@DisplayName("Reglas de la agenda (RN01–RN04, prueba T05 y T08)")
class ReglasCitaTest {

    private static final LocalDate LUNES = LocalDate.of(2026, 10, 26);
    /** Domingo 25/10/2026 a las 10:00: todas las citas del lunes están en el futuro. */
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 10, 25, 10, 0);

    private static Cita cita(String inicio, String fin, EstadoCita estado) {
        Cita c = new Cita();
        c.setFecha(LUNES);
        c.setHoraInicio(LocalTime.parse(inicio));
        c.setHoraFin(LocalTime.parse(fin));
        c.setEstado(estado);
        return c;
    }

    private static HorarioOdontologo horario(int dia, String inicio, String fin, boolean activo) {
        HorarioOdontologo h = new HorarioOdontologo();
        h.setDiaSemana(dia);
        h.setHoraInicio(LocalTime.parse(inicio));
        h.setHoraFin(LocalTime.parse(fin));
        h.setActivo(activo);
        return h;
    }

    private static LocalTime t(String hora) {
        return LocalTime.parse(hora);
    }

    @Nested
    @DisplayName("Cruces de citas (RN01)")
    class Cruces {

        /** Ya hay una cita programada de 10:00 a 10:30. */
        private final Cita existente = cita("10:00", "10:30", EstadoCita.PROGRAMADA);

        @ParameterizedTest(name = "{0}–{1} se cruza con 10:00–10:30")
        @CsvSource({
                "09:45, 10:15",  // se cruza por el inicio
                "10:15, 10:45",  // se cruza por el fin
                "10:00, 10:30",  // la misma hora
                "09:30, 11:00",  // la contiene
                "10:05, 10:20"   // está dentro
        })
        void se_cruza(String inicio, String fin) {
            assertTrue(ReglasCita.cruce(List.of(existente), t(inicio), t(fin), null).isPresent());
        }

        @ParameterizedTest(name = "{0}–{1} es contigua a 10:00–10:30 y no se cruza")
        @CsvSource({"09:30, 10:00", "10:30, 11:00"})
        void contiguas_no_se_cruzan(String inicio, String fin) {
            assertTrue(ReglasCita.cruce(List.of(existente), t(inicio), t(fin), null).isEmpty());
        }

        @Test
        @DisplayName("devuelve la cita con la que choca (para decirlo en el mensaje)")
        void devuelve_la_cita_que_choca() {
            Cita otra = cita("11:00", "11:30", EstadoCita.PROGRAMADA);

            assertSame(otra, ReglasCita.cruce(List.of(existente, otra), t("11:15"), t("11:45"), null).orElseThrow());
        }

        @Test
        @DisplayName("al reprogramar no choca consigo misma (RN12)")
        void reprogramar_excluye_la_propia() {
            assertTrue(ReglasCita.cruce(List.of(existente), t("10:15"), t("10:45"), existente).isEmpty());
        }

        @Test
        @DisplayName("al reprogramar sí choca con las demás")
        void reprogramar_choca_con_otra() {
            Cita otra = cita("10:30", "11:00", EstadoCita.PROGRAMADA);

            assertSame(otra, ReglasCita.cruce(List.of(existente, otra), t("10:15"), t("10:45"), existente).orElseThrow());
        }

        @ParameterizedTest(name = "una cita {0} ocupa la hora")
        @EnumSource(value = EstadoCita.class, names = {"PROGRAMADA", "ATENDIDA"})
        void programadas_y_atendidas_ocupan(EstadoCita estado) {
            List<Cita> citas = List.of(cita("10:00", "10:30", estado));

            assertTrue(ReglasCita.cruce(citas, t("10:00"), t("10:30"), null).isPresent());
        }

        @ParameterizedTest(name = "una cita {0} deja la hora libre")
        @EnumSource(value = EstadoCita.class, names = {"CANCELADA", "NO_ASISTIO"})
        void canceladas_e_inasistencias_no_ocupan(EstadoCita estado) {
            List<Cita> citas = List.of(cita("10:00", "10:30", estado));

            assertTrue(ReglasCita.cruce(citas, t("10:00"), t("10:30"), null).isEmpty());
        }
    }

    @Nested
    @DisplayName("Dentro del horario (RN02)")
    class Horario {

        private final List<HorarioOdontologo> horarios = List.of(
                horario(1, "08:00", "13:00", true),
                horario(1, "15:00", "19:00", true),
                horario(1, "13:00", "15:00", false),  // desactivado
                horario(2, "08:00", "20:00", true));  // martes

        @ParameterizedTest(name = "lunes {0}–{1} está dentro")
        @CsvSource({"08:00, 08:30", "12:30, 13:00", "15:00, 19:00"})
        void dentro(String inicio, String fin) {
            assertTrue(ReglasCita.dentroDeHorario(horarios, LUNES, t(inicio), t(fin)));
        }

        @ParameterizedTest(name = "lunes {0}–{1} está fuera")
        @CsvSource({
                "07:45, 08:15",  // empieza antes de abrir
                "12:45, 13:15",  // termina después de cerrar la mañana
                "13:30, 14:00",  // cae en el horario desactivado
                "19:00, 19:30"   // después del cierre
        })
        void fuera(String inicio, String fin) {
            assertFalse(ReglasCita.dentroDeHorario(horarios, LUNES, t(inicio), t(fin)));
        }

        @Test
        @DisplayName("el horario del martes no sirve para el lunes, ni el del lunes para el domingo")
        void otro_dia_no_cuenta() {
            assertAll(
                    () -> assertFalse(ReglasCita.dentroDeHorario(horarios, LUNES, t("19:00"), t("19:30"))),
                    () -> assertFalse(ReglasCita.dentroDeHorario(horarios, LUNES.minusDays(1), t("09:00"), t("09:30"))));
        }

        @Test
        @DisplayName("el texto del horario del día lista solo los intervalos activos, en orden")
        void texto_del_horario() {
            assertAll(
                    () -> assertEquals("08:00–13:00, 15:00–19:00", ReglasCita.horarioTexto(ReglasCita.delDia(horarios, LUNES))),
                    () -> assertEquals("", ReglasCita.horarioTexto(ReglasCita.delDia(horarios, LUNES.minusDays(1)))));
        }
    }

    @Nested
    @DisplayName("Formulario de la cita (RN03 y datos)")
    class Formulario_ {

        private Formulario nueva(String fecha, String inicio, String duracion) {
            return new Formulario().poner("dni", "45128763").poner("odontologo", "1")
                    .poner("fecha", fecha).poner("inicio", inicio).poner("duracion", duracion);
        }

        @Test
        @DisplayName("una cita del lunes a las 09:00 de 30 minutos es válida")
        void valida() {
            assertTrue(ReglasCita.validar(nueva("2026-10-26", "09:00", "30"), AHORA).isEmpty());
        }

        @Test
        @DisplayName("no se agenda ayer (error en la fecha)")
        void ayer() {
            Map<String, String> errores = ReglasCita.validar(nueva("2026-10-24", "09:00", "30"), AHORA);

            assertTrue(errores.get("fecha").contains("pasado"));
        }

        @Test
        @DisplayName("hoy a una hora que ya pasó no (error en la hora); hoy más tarde sí")
        void hoy_antes_y_despues() {
            assertAll(
                    () -> assertTrue(ReglasCita.validar(nueva("2026-10-25", "09:45", "30"), AHORA).get("inicio").contains("pasado")),
                    () -> assertTrue(ReglasCita.validar(nueva("2026-10-25", "10:00", "30"), AHORA).containsKey("inicio")),
                    () -> assertTrue(ReglasCita.validar(nueva("2026-10-25", "10:15", "30"), AHORA).isEmpty()));
        }

        @Test
        @DisplayName("no pasa de la medianoche (RN02)")
        void medianoche() {
            assertTrue(ReglasCita.validar(nueva("2026-10-26", "23:30", "60"), AHORA).containsKey("duracion"));
        }

        @Test
        @DisplayName("no más de 180 días adelante")
        void muy_adelante() {
            assertAll(
                    () -> assertTrue(ReglasCita.validar(nueva(AHORA.toLocalDate().plusDays(180).toString(), "09:00", "30"), AHORA).isEmpty()),
                    () -> assertTrue(ReglasCita.validar(nueva(AHORA.toLocalDate().plusDays(181).toString(), "09:00", "30"), AHORA).containsKey("fecha")));
        }

        @ParameterizedTest(name = "hora ''{0}'' no es válida")
        @ValueSource(strings = {"", "9", "09:10", "25:00", "09:00:30", "nueve"})
        void hora_invalida(String inicio) {
            assertTrue(ReglasCita.validar(nueva("2026-10-26", inicio, "30"), AHORA).containsKey("inicio"));
        }

        @ParameterizedTest(name = "duración ''{0}'' no es válida")
        @ValueSource(strings = {"", "0", "20", "-30", "240", "treinta"})
        void duracion_invalida(String duracion) {
            assertTrue(ReglasCita.validar(nueva("2026-10-26", "09:00", duracion), AHORA).containsKey("duracion"));
        }

        @ParameterizedTest(name = "DNI ''{0}'' no es válido")
        @ValueSource(strings = {"", "1234567", "123456789", "4512876A"})
        void dni_invalido(String dni) {
            assertTrue(ReglasCita.validar(nueva("2026-10-26", "09:00", "30").poner("dni", dni), AHORA).containsKey("dni"));
        }

        @Test
        @DisplayName("al reprogramar (con id) no se revisan el DNI ni el odontólogo: no cambian")
        void reprogramar_no_pide_paciente() {
            Formulario f = new Formulario().poner("id", "7")
                    .poner("fecha", "2026-10-26").poner("inicio", "09:00").poner("duracion", "45");

            assertTrue(ReglasCita.validar(f, AHORA).isEmpty());
        }

        @Test
        @DisplayName("la hora de fin se calcula; si pasa de la medianoche es null")
        void fin() {
            assertAll(
                    () -> assertEquals(t("09:45"), ReglasCita.fin(t("09:00"), 45)),
                    () -> assertNull(ReglasCita.fin(t("23:30"), 30)));
        }
    }

    @Nested
    @DisplayName("Cambios de estado (RN04)")
    class Estados {

        @Test
        @DisplayName("se cancela una cita programada que todavía no empieza")
        void cancelar_antes() {
            Cita c = cita("10:00", "10:30", EstadoCita.PROGRAMADA);

            assertAll(
                    () -> assertTrue(c.puedeCancelar(LUNES.atTime(9, 59))),
                    () -> assertFalse(c.puedeCancelar(LUNES.atTime(10, 0)), "ya empezó"),
                    () -> assertFalse(c.puedeCancelar(LUNES.atTime(11, 0)), "ya pasó: es inasistencia"));
        }

        @Test
        @DisplayName("la inasistencia se marca recién al llegar la hora de fin")
        void inasistencia_despues_del_fin() {
            Cita c = cita("10:00", "10:30", EstadoCita.PROGRAMADA);

            assertAll(
                    () -> assertFalse(c.puedeMarcarInasistencia(LUNES.atTime(10, 15)), "todavía no termina"),
                    () -> assertTrue(c.puedeMarcarInasistencia(LUNES.atTime(10, 30))),
                    () -> assertTrue(c.puedeMarcarInasistencia(LUNES.plusDays(1).atTime(8, 0))));
        }

        @ParameterizedTest(name = "una cita {0} ya no cambia")
        @EnumSource(value = EstadoCita.class, names = {"ATENDIDA", "CANCELADA", "NO_ASISTIO"})
        void estados_finales(EstadoCita estado) {
            Cita c = cita("10:00", "10:30", estado);

            assertAll(
                    () -> assertFalse(c.isProgramada(), "no se reprograma"),
                    () -> assertFalse(c.puedeCancelar(LUNES.atTime(8, 0)), "no se cancela"),
                    () -> assertFalse(c.puedeMarcarInasistencia(LUNES.atTime(12, 0)), "no se marca inasistencia"));
        }

        @Test
        @DisplayName("duración y texto de horas")
        void duracion_y_texto() {
            Cita c = cita("10:00", "10:45", EstadoCita.PROGRAMADA);

            assertAll(
                    () -> assertEquals(45, c.getDuracion()),
                    () -> assertEquals("10:00–10:45", c.getHorasTexto()));
        }
    }
}
