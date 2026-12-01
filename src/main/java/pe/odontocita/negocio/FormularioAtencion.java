package pe.odontocita.negocio;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import pe.odontocita.modelo.Atencion;
import pe.odontocita.modelo.DetalleAtencion;

/**
 * Lo que el odontólogo escribió en el formulario de atención (maestro-detalle):
 * la cabecera (observaciones) y una fila por tratamiento. Las filas llegan como dos listas paralelas,
 * "tratamiento" y "cantidad", porque el formulario repite esos dos campos en cada fila.
 * Si hay errores, el JSP vuelve a dibujar las filas tal como estaban.
 */
public class FormularioAtencion {

    private String id = "";
    private String cita = "";
    private String version = "";
    /** Plan que cubre la atención (vacío si se cobra aparte). */
    private String plan = "";
    private String observaciones = "";
    private final List<Fila> filas = new ArrayList<>();

    /** Lee los campos enviados (request.getParameterMap()). Las filas sin tratamiento elegido se ignoran. */
    public static FormularioAtencion desde(Map<String, String[]> parametros) {
        FormularioAtencion f = new FormularioAtencion();
        f.id = uno(parametros, "id");
        f.cita = uno(parametros, "cita");
        f.version = uno(parametros, "version");
        f.plan = uno(parametros, "plan");
        f.observaciones = uno(parametros, "observaciones");
        String[] tratamientos = parametros.getOrDefault("tratamiento", new String[0]);
        String[] cantidades = parametros.getOrDefault("cantidad", new String[0]);
        for (int i = 0; i < tratamientos.length; i++) {
            String tratamiento = tratamientos[i] == null ? "" : tratamientos[i].trim();
            String cantidad = i < cantidades.length && cantidades[i] != null ? cantidades[i].trim() : "";
            if (!tratamiento.isEmpty()) {
                f.filas.add(new Fila(tratamiento, cantidad));
            }
        }
        return f;
    }

    /** Para corregir: el formulario lleno con la atención guardada. */
    public static FormularioAtencion de(Atencion a) {
        FormularioAtencion f = new FormularioAtencion();
        f.id = a.getId().toString();
        f.cita = a.getCita().getId().toString();
        f.version = String.valueOf(a.getVersion());
        f.plan = a.getPlan() == null ? "" : a.getPlan().getId().toString();
        f.observaciones = a.getObservaciones() == null ? "" : a.getObservaciones();
        for (DetalleAtencion d : a.getDetalles()) {
            f.filas.add(new Fila(d.getTratamiento().getId().toString(), String.valueOf(d.getCantidad())));
        }
        return f;
    }

    /** Nueva atención desde una cita. */
    public static FormularioAtencion nueva(int idCita) {
        return nueva(idCita, "");
    }

    /** Nueva atención desde una cita, dentro de un plan (plan vacío = fuera de plan). */
    public static FormularioAtencion nueva(int idCita, String plan) {
        FormularioAtencion f = new FormularioAtencion();
        f.cita = String.valueOf(idCita);
        f.plan = plan == null ? "" : plan.trim();
        return f;
    }

    private static String uno(Map<String, String[]> parametros, String campo) {
        String[] v = parametros.get(campo);
        return v == null || v.length == 0 || v[0] == null ? "" : v[0].trim();
    }

    public boolean isNueva() {
        return id.isEmpty();
    }

    public String getId() {
        return id;
    }

    public String getCita() {
        return cita;
    }

    public String getVersion() {
        return version;
    }

    public String getPlan() {
        return plan;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public List<Fila> getFilas() {
        return filas;
    }

    /** Una fila del detalle, como texto. */
    public static class Fila {

        private final String tratamiento;
        private final String cantidad;

        public Fila(String tratamiento, String cantidad) {
            this.tratamiento = tratamiento;
            this.cantidad = cantidad;
        }

        public String getTratamiento() {
            return tratamiento;
        }

        public String getCantidad() {
            return cantidad;
        }
    }
}
