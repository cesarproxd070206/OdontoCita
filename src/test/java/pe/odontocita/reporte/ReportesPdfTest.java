package pe.odontocita.reporte;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pe.odontocita.dao.ReporteDAO.CobroPorMetodo;
import pe.odontocita.dao.ReporteDAO.IngresoTratamiento;
import pe.odontocita.modelo.Cita;
import pe.odontocita.modelo.EstadoCita;
import pe.odontocita.modelo.MetodoPago;
import pe.odontocita.modelo.Odontologo;
import pe.odontocita.modelo.Paciente;

/** RF14–RF15: los dos reportes salen en PDF con JasperReports y traen lo que deben. */
@DisplayName("Reportes PDF de agenda e ingresos")
class ReportesPdfTest {

    private static final LocalDate LUNES = LocalDate.of(2026, 10, 26);

    /** Texto de todas las páginas del PDF. */
    private static String texto(byte[] pdf) throws IOException {
        PdfReader lector = new PdfReader(pdf);
        try {
            StringBuilder texto = new StringBuilder();
            PdfTextExtractor extractor = new PdfTextExtractor(lector);
            for (int pagina = 1; pagina <= lector.getNumberOfPages(); pagina++) {
                texto.append(extractor.getTextFromPage(pagina)).append('\n');
            }
            return texto.toString();
        } finally {
            lector.close();
        }
    }

    private static Odontologo odontologo(String nombres, String apellidos) {
        Odontologo o = new Odontologo();
        o.setNombres(nombres);
        o.setApellidos(apellidos);
        return o;
    }

    private static Cita cita(Odontologo o, String inicio, String paciente, EstadoCita estado) {
        Paciente p = new Paciente();
        p.setNombres(paciente);
        p.setApellidos("Peña");
        p.setDni("45128763");
        p.setAlergias("Penicilina");
        Cita c = new Cita();
        c.setOdontologo(o);
        c.setPaciente(p);
        c.setFecha(LUNES);
        c.setHoraInicio(LocalTime.parse(inicio));
        c.setHoraFin(LocalTime.parse(inicio).plusMinutes(30));
        c.setMotivo("Control");
        c.setEstado(estado);
        return c;
    }

    @Nested
    @DisplayName("Agenda del día (RF14)")
    class Agenda {

        @Test
        @DisplayName("agrupa por odontólogo, en orden de apellido y de hora, sin alergias")
        void agrupa_por_odontologo() throws IOException {
            Odontologo vega = odontologo("Martín", "Vega Salazar");
            Odontologo rojas = odontologo("Lucía", "Rojas Paredes");
            List<Cita> citas = List.of(
                    cita(vega, "10:00", "Ana", EstadoCita.PROGRAMADA),
                    cita(rojas, "09:00", "Beto", EstadoCita.ATENDIDA),
                    cita(rojas, "08:00", "Carla", EstadoCita.CANCELADA));

            String t = texto(AgendaPdf.generar(LUNES, citas, "Todos los odontólogos"));

            assertAll(
                    () -> assertTrue(t.contains("Agenda del día"), t),
                    () -> assertTrue(t.contains("Lunes 26 de octubre de 2026"), t),
                    () -> assertTrue(t.contains("3 citas · 1 por atender"), t),
                    () -> assertTrue(t.indexOf("Lucía Rojas Paredes") < t.indexOf("Martín Vega Salazar"), "Rojas antes que Vega"),
                    () -> assertTrue(t.indexOf("Carla Peña") < t.indexOf("Beto Peña"), "08:00 antes que 09:00"),
                    () -> assertTrue(t.contains("2 citas"), "subtotal de Rojas"),
                    () -> assertTrue(t.contains("Cancelada"), "el estado va con su nombre"),
                    () -> assertFalse(t.contains("Penicilina"), "sin datos clínicos"));
        }

        @Test
        @DisplayName("un día sin citas igual sale, con el aviso")
        void dia_vacio() throws IOException {
            String t = texto(AgendaPdf.generar(LUNES, List.of(), "Lucía Rojas Paredes"));

            assertAll(
                    () -> assertTrue(t.contains("No hay citas para este día."), t),
                    () -> assertTrue(t.contains("Lucía Rojas Paredes"), t));
        }
    }

    @Nested
    @DisplayName("Ingresos del mes (RF15)")
    class Ingresos {

        @Test
        @DisplayName("tratamientos con veces, monto y porcentaje; medios de pago y total")
        void con_cobros() throws IOException {
            List<IngresoTratamiento> tratamientos = List.of(
                    new IngresoTratamiento("Endodoncia unirradicular", 4L, new BigDecimal("1400.00")),
                    new IngresoTratamiento("Consulta y diagnóstico", 12L, new BigDecimal("600.00")));
            List<CobroPorMetodo> metodos = List.of(
                    new CobroPorMetodo(MetodoPago.EFECTIVO, 7L, new BigDecimal("1250.00")),
                    new CobroPorMetodo(MetodoPago.YAPE_PLIN, 3L, new BigDecimal("750.00")));

            String t = texto(IngresosPdf.generar(YearMonth.of(2026, 10), tratamientos, metodos));

            assertAll(
                    () -> assertTrue(t.contains("Octubre de 2026"), t),
                    () -> assertTrue(t.contains("S/ 2,000.00"), t),
                    () -> assertTrue(t.contains("1,400.00"), t),
                    () -> assertTrue(t.contains("70.0 %"), t),
                    () -> assertTrue(t.contains("Efectivo (7 cobros)"), t),
                    () -> assertTrue(t.contains("Tarjeta (0 cobros)"), "el medio sin cobros también aparece"),
                    () -> assertFalse(t.contains("No hubo cobros"), t));
        }

        @Test
        @DisplayName("un mes sin cobros sale en cero, con el aviso")
        void sin_cobros() throws IOException {
            String t = texto(IngresosPdf.generar(YearMonth.of(2026, 1), List.of(), List.of()));

            assertAll(
                    () -> assertTrue(t.contains("No hubo cobros en este mes."), t),
                    () -> assertTrue(t.contains("S/ 0.00"), t));
        }

        @ParameterizedTest(name = "{0} de {1} = {2} %")
        @CsvSource({"1400.00, 2000.00, 70.0", "1, 3, 33.3", "2, 3, 66.7", "50, 0, 0"})
        void porcentaje(String monto, String total, String esperado) {
            BigDecimal calculado = IngresosPdf.porcentaje(new BigDecimal(monto), new BigDecimal(total));

            assertEquals(0, new BigDecimal(esperado).compareTo(calculado), "salió " + calculado);
        }
    }
}
