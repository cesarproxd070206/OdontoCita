package pe.odontocita.negocio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.odontocita.modelo.Cita;
import pe.odontocita.modelo.HorarioOdontologo;

@DisplayName("Quitar un horario sin dejar citas fuera (RN12)")
class HorarioNegocioTest {

    private static final LocalDate LUNES = LocalDate.of(2026, 10, 26);

    private static HorarioOdontologo horario(int dia, String inicio, String fin) {
        HorarioOdontologo h = new HorarioOdontologo();
        h.setDiaSemana(dia);
        h.setHoraInicio(LocalTime.parse(inicio));
        h.setHoraFin(LocalTime.parse(fin));
        return h;
    }

    private static Cita cita(LocalDate fecha, String inicio, String fin) {
        Cita c = new Cita();
        c.setFecha(fecha);
        c.setHoraInicio(LocalTime.parse(inicio));
        c.setHoraFin(LocalTime.parse(fin));
        return c;
    }

    @Test
    @DisplayName("una cita del lunes 9:00 queda fuera si se quita el horario de lunes 8–13")
    void cita_quedaria_fuera() {
        HorarioOdontologo manana = horario(1, "08:00", "13:00");

        long fuera = HorarioNegocio.citasQueQuedarianFuera(manana, List.of(manana), List.of(cita(LUNES, "09:00", "09:30")));

        assertEquals(1, fuera);
    }

    @Test
    @DisplayName("no cuenta si otro horario activo del mismo día cubre la cita")
    void cubierta_por_otro_horario() {
        HorarioOdontologo manana = horario(1, "08:00", "13:00");
        HorarioOdontologo largo = horario(1, "08:00", "18:00");

        long fuera = HorarioNegocio.citasQueQuedarianFuera(manana, List.of(manana, largo), List.of(cita(LUNES, "09:00", "09:30")));

        assertEquals(0, fuera);
    }

    @Test
    @DisplayName("no cuenta las citas de otro día ni las de otra franja")
    void otras_citas_no_cuentan() {
        HorarioOdontologo manana = horario(1, "08:00", "13:00");
        List<Cita> citas = List.of(
                cita(LUNES.plusDays(1), "09:00", "09:30"),  // martes
                cita(LUNES, "15:00", "15:30"));            // lunes por la tarde

        assertEquals(0, HorarioNegocio.citasQueQuedarianFuera(manana, List.of(manana), citas));
    }

    @Test
    @DisplayName("un horario desactivado no cubre a nadie")
    void horario_inactivo_no_cubre() {
        HorarioOdontologo manana = horario(1, "08:00", "13:00");
        HorarioOdontologo inactivo = horario(1, "08:00", "18:00");
        inactivo.setActivo(false);

        long fuera = HorarioNegocio.citasQueQuedarianFuera(manana, List.of(manana, inactivo), List.of(cita(LUNES, "09:00", "09:30")));

        assertEquals(1, fuera);
    }
}
