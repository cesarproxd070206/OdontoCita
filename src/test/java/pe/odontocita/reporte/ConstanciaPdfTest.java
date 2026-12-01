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
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.odontocita.modelo.Atencion;
import pe.odontocita.modelo.Cita;
import pe.odontocita.modelo.MetodoPago;
import pe.odontocita.modelo.Odontologo;
import pe.odontocita.modelo.Paciente;
import pe.odontocita.modelo.Pago;
import pe.odontocita.modelo.Tratamiento;
import pe.odontocita.modelo.Usuario;
import pe.odontocita.negocio.ReglasAtencion;

/** RF13: la constancia sale en PDF con JasperReports, con los datos del cobro y sin datos clínicos. */
@DisplayName("Constancia en PDF (JasperReports)")
class ConstanciaPdfTest {

    private static byte[] pdf;
    private static String texto;

    @BeforeAll
    static void generar() throws IOException {
        Paciente paciente = new Paciente();
        paciente.setNombres("María José");
        paciente.setApellidos("Ñique Peña");
        paciente.setDni("45128763");
        paciente.setAlergias("Penicilina");
        Odontologo odontologo = new Odontologo();
        odontologo.setNombres("Lucía");
        odontologo.setApellidos("Rojas Paredes");
        odontologo.setCop("COP-21458");
        Cita cita = new Cita();
        cita.setPaciente(paciente);
        cita.setOdontologo(odontologo);
        cita.setFecha(LocalDate.of(2026, 10, 26));
        cita.setHoraInicio(LocalTime.of(9, 0));
        cita.setHoraFin(LocalTime.of(9, 30));

        Atencion atencion = new Atencion();
        atencion.setCita(cita);
        atencion.setObservaciones("Caries profunda en pieza 36");
        ReglasAtencion.aplicar(atencion, Map.of(1, 1, 2, 2),
                Map.of(1, tratamiento(1, "Consulta y diagnóstico", "50.00"), 2, tratamiento(2, "Resina simple", "1120.00")));

        Usuario recepcion = new Usuario();
        recepcion.setUsername("recepcion");
        recepcion.setNombreCompleto("Milagros Torres Peña");
        Pago pago = new Pago();
        pago.setAtencion(atencion);
        pago.setMonto(atencion.getTotal());
        pago.setMetodo(MetodoPago.YAPE_PLIN);
        pago.setReferencia("00987654");
        pago.setUsuario(recepcion);

        pdf = ConstanciaPdf.generar(atencion, pago);
        PdfReader lector = new PdfReader(pdf);
        try {
            texto = new PdfTextExtractor(lector).getTextFromPage(1);
        } finally {
            lector.close();
        }
    }

    private static Tratamiento tratamiento(int id, String nombre, String precio) {
        Tratamiento t = new Tratamiento();
        t.setNombre(nombre);
        t.setPrecio(new BigDecimal(precio));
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
    @DisplayName("es un PDF de una sola página")
    void es_pdf() throws IOException {
        PdfReader lector = new PdfReader(pdf);
        try {
            assertAll(
                    () -> assertEquals("%PDF", new String(pdf, 0, 4)),
                    () -> assertEquals(1, lector.getNumberOfPages()));
        } finally {
            lector.close();
        }
    }

    @Test
    @DisplayName("trae paciente con tildes y ñ, odontólogo, cita, tratamientos y total con miles")
    void trae_los_datos() {
        assertAll(
                () -> assertTrue(texto.contains("Constancia de atención y pago"), texto),
                () -> assertTrue(texto.contains("María José Ñique Peña"), texto),
                () -> assertTrue(texto.contains("45128763"), texto),
                () -> assertTrue(texto.contains("COP-21458"), texto),
                () -> assertTrue(texto.contains("26/10/2026, 09:00–09:30"), texto),
                () -> assertTrue(texto.contains("Resina simple"), texto),
                () -> assertTrue(texto.contains("2,240.00"), texto),
                () -> assertTrue(texto.contains("S/ 2,290.00"), texto),
                () -> assertTrue(texto.contains("Yape / Plin"), texto),
                () -> assertTrue(texto.contains("00987654"), texto));
    }

    @Test
    @DisplayName("dice quién cobró con el nombre de la persona, no con su usuario")
    void trae_quien_cobro() {
        assertTrue(texto.contains("Milagros Torres Peña"), texto);
    }

    @Test
    @DisplayName("NO trae observaciones clínicas ni alergias (RF13)")
    void sin_datos_clinicos() {
        assertAll(
                () -> assertFalse(texto.contains("Caries"), texto),
                () -> assertFalse(texto.contains("Penicilina"), texto));
    }
}
