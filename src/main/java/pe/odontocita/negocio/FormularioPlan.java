package pe.odontocita.negocio;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Lo que el odontólogo escribió al armar un plan de tratamiento (maestro-detalle):
 * la cabecera (paciente, diagnóstico, cuotas y primer vencimiento) y una fila por tratamiento.
 * Las filas llegan igual que en la atención: dos listas paralelas, "tratamiento" y "cantidad".
 */
public class FormularioPlan {

    private String paciente = "";
    private String diagnostico = "";
    private String cuotas = "";
    private String primeraCuota = "";
    private final List<FormularioAtencion.Fila> filas = new ArrayList<>();

    /** Lee los campos enviados (request.getParameterMap()). Las filas sin tratamiento elegido se ignoran. */
    public static FormularioPlan desde(Map<String, String[]> parametros) {
        FormularioPlan f = new FormularioPlan();
        f.paciente = uno(parametros, "paciente");
        f.diagnostico = uno(parametros, "diagnostico");
        f.cuotas = uno(parametros, "cuotas");
        f.primeraCuota = uno(parametros, "primeraCuota");
        String[] tratamientos = parametros.getOrDefault("tratamiento", new String[0]);
        String[] cantidades = parametros.getOrDefault("cantidad", new String[0]);
        for (int i = 0; i < tratamientos.length; i++) {
            String tratamiento = tratamientos[i] == null ? "" : tratamientos[i].trim();
            String cantidad = i < cantidades.length && cantidades[i] != null ? cantidades[i].trim() : "";
            if (!tratamiento.isEmpty()) {
                f.filas.add(new FormularioAtencion.Fila(tratamiento, cantidad));
            }
        }
        return f;
    }

    /** Plan nuevo para un paciente: una cuota que vence hoy (se puede cambiar). */
    public static FormularioPlan nuevo(int idPaciente, LocalDate hoy) {
        FormularioPlan f = new FormularioPlan();
        f.paciente = String.valueOf(idPaciente);
        f.cuotas = "1";
        f.primeraCuota = hoy.toString();
        return f;
    }

    private static String uno(Map<String, String[]> parametros, String campo) {
        String[] v = parametros.get(campo);
        return v == null || v.length == 0 || v[0] == null ? "" : v[0].trim();
    }

    public String getPaciente() {
        return paciente;
    }

    public String getDiagnostico() {
        return diagnostico;
    }

    public String getCuotas() {
        return cuotas;
    }

    public String getPrimeraCuota() {
        return primeraCuota;
    }

    public List<FormularioAtencion.Fila> getFilas() {
        return filas;
    }
}
