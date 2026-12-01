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
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.odontocita.modelo.CuotaPlan;
import pe.odontocita.modelo.DetallePlan;
import pe.odontocita.modelo.MetodoPago;
import pe.odontocita.modelo.Odontologo;
import pe.odontocita.modelo.Paciente;
import pe.odontocita.modelo.PlanTratamiento;
import pe.odontocita.modelo.Usuario;

/** RF16: la constancia del pago de una cuota sale en PDF, con el cronograma y sin datos clínicos. */
@DisplayName("Constancia de cuota en PDF (JasperReports)")
class ConstanciaCuotaPdfTest {

    private static PlanTratamiento plan;
    private static String texto;
    private static byte[] pdf;

    /** Plan de S/ 1,000 en 3 cuotas (333.33, 333.33 y 333.34); se emite la constancia de la cuota 2. */
    @BeforeAll
    static void generar() throws IOException {
        Paciente paciente = new Paciente();
        paciente.setNombres("María José");
        paciente.setApellidos("Ñique Peña");
        paciente.setDni("45128763");
        paciente.setAlergias("Penicilina");
        Odontologo odontologo = new Odontologo();
        odontologo.setNombres("Martín");
        odontologo.setApellidos("Vega Salazar");
        odontologo.setCop("COP-18733");

        plan = new PlanTratamiento();
        plan.setPaciente(paciente);
        plan.setOdontologo(odontologo);
        plan.setDiagnostico("Apiñamiento dental leve");
        plan.setNumeroCuotas(3);
        DetallePlan d = new DetallePlan();
        d.setCantidad(1);
        d.setPrecioUnitario(new BigDecimal("1000.00"));
        plan.agregarDetalle(d);
        plan.recalcularTotal();
        plan.agregarCuota(new CuotaPlan(1, LocalDate.of(2026, 10, 9), new BigDecimal("333.33")));
        plan.agregarCuota(new CuotaPlan(2, LocalDate.of(2026, 11, 9), new BigDecimal("333.33")));
        plan.agregarCuota(new CuotaPlan(3, LocalDate.of(2026, 12, 9), new BigDecimal("333.34")));

        Usuario recepcion = new Usuario();
        recepcion.setUsername("recepcion");
        recepcion.setNombreCompleto("Milagros Torres Peña");
        plan.getCuotas().get(0).pagar(MetodoPago.EFECTIVO, null, recepcion, LocalDateTime.of(2026, 10, 9, 10, 0));
        CuotaPlan segunda = plan.getCuotas().get(1);
        segunda.pagar(MetodoPago.YAPE_PLIN, "00451234", recepcion, LocalDateTime.of(2026, 11, 18, 8, 51));

        pdf = ConstanciaCuotaPdf.generar(plan, segunda);
        PdfReader lector = new PdfReader(pdf);
        try {
            texto = new PdfTextExtractor(lector).getTextFromPage(1);
        } finally {
            lector.close();
        }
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
    @DisplayName("trae paciente con tildes y ñ, la cuota, el monto, el medio y quién cobró")
    void trae_los_datos() {
        assertAll(
                () -> assertTrue(texto.contains("Constancia de pago de cuota"), texto),
                () -> assertTrue(texto.contains("María José Ñique Peña"), texto),
                () -> assertTrue(texto.contains("COP-18733"), texto),
                () -> assertTrue(texto.contains("2 de 3"), texto),
                () -> assertTrue(texto.contains("S/ 333.33"), texto),
                () -> assertTrue(texto.contains("Yape / Plin"), texto),
                () -> assertTrue(texto.contains("00451234"), texto),
                () -> assertTrue(texto.contains("Milagros Torres Peña"), texto));
    }

    @Test
    @DisplayName("el cronograma marca esta cuota, la anterior pagada y la siguiente por cobrar")
    void cronograma() {
        assertAll(
                () -> assertTrue(texto.contains("Esta cuota"), texto),
                () -> assertTrue(texto.contains("Pagada el 09/10/2026"), texto),
                () -> assertTrue(texto.contains("Por cobrar"), texto),
                () -> assertTrue(texto.contains("09/12/2026"), texto));
    }

    @Test
    @DisplayName("el saldo es lo que faltaba justo después de esta cuota (S/ 333.34)")
    void saldo() {
        assertAll(
                () -> assertEquals(0, ConstanciaCuotaPdf.saldoDespuesDe(plan, 2).compareTo(new BigDecimal("333.34"))),
                () -> assertEquals(0, ConstanciaCuotaPdf.saldoDespuesDe(plan, 3).signum()),
                () -> assertTrue(texto.contains("S/ 333.34"), texto));
    }

    @Test
    @DisplayName("NO trae el diagnóstico ni las alergias")
    void sin_datos_clinicos() {
        assertAll(
                () -> assertFalse(texto.contains("Apiñamiento"), texto),
                () -> assertFalse(texto.contains("Penicilina"), texto));
    }
}
