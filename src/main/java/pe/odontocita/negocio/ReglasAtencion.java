package pe.odontocita.negocio;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import pe.odontocita.modelo.Atencion;
import pe.odontocita.modelo.DetalleAtencion;
import pe.odontocita.modelo.Tratamiento;

/**
 * Reglas de la atención (RN06, RN07) sin base de datos, para probarlas con JUnit.
 */
public final class ReglasAtencion {

    /** Tope por tratamiento: 32 piezas dentales (igual que el CHECK de la base). */
    public static final int MAX_CANTIDAD = 32;
    /** Filas que se aceptan en un formulario. */
    public static final int MAX_FILAS = 30;

    private static final Pattern NUMERO = Pattern.compile("\\d{1,9}");
    private static final Pattern CANTIDAD = Pattern.compile("\\d{1,2}");

    private ReglasAtencion() {
    }

    /** La forma de los datos: observaciones, al menos una fila y cada fila con tratamiento y cantidad de 1 a 32. */
    public static Map<String, String> validar(FormularioAtencion f) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (f.getObservaciones().length() > 500) {
            errores.put("observaciones", "Las observaciones no pueden pasar de 500 caracteres.");
        }
        List<FormularioAtencion.Fila> filas = f.getFilas();
        if (filas.isEmpty()) {
            errores.put("filas", "Agrega al menos un tratamiento.");
            return errores;
        }
        if (filas.size() > MAX_FILAS) {
            errores.put("filas", "Son demasiadas filas (máximo " + MAX_FILAS + ").");
            return errores;
        }
        List<String> malas = new ArrayList<>();
        for (int i = 0; i < filas.size(); i++) {
            if (!NUMERO.matcher(filas.get(i).getTratamiento()).matches() || cantidad(filas.get(i).getCantidad()) == null) {
                malas.add(String.valueOf(i + 1));
            }
        }
        if (!malas.isEmpty()) {
            errores.put("filas", (malas.size() == 1 ? "Revisa la fila " : "Revisa las filas ") + String.join(", ", malas)
                    + ": elige el tratamiento y escribe una cantidad entera de 1 a " + MAX_CANTIDAD + ".");
            return errores;
        }
        for (int total : cantidades(f).values()) {
            if (total > MAX_CANTIDAD) {
                errores.put("filas", "Un mismo tratamiento no puede pasar de " + MAX_CANTIDAD
                        + " en total (las filas repetidas se suman).");
                break;
            }
        }
        return errores;
    }

    /** "3" -> 3 si está entre 1 y 32; si no, null. */
    static Integer cantidad(String texto) {
        if (!CANTIDAD.matcher(texto).matches()) {
            return null;
        }
        int cantidad = Integer.parseInt(texto);
        return cantidad >= 1 && cantidad <= MAX_CANTIDAD ? cantidad : null;
    }

    /**
     * Tratamiento -> cantidad, en el orden de las filas. Un tratamiento va una sola vez por atención:
     * si el odontólogo lo puso en dos filas, se suman las cantidades. Llamar después de validar.
     */
    public static Map<Integer, Integer> cantidades(FormularioAtencion f) {
        Map<Integer, Integer> cantidades = new LinkedHashMap<>();
        for (FormularioAtencion.Fila fila : f.getFilas()) {
            cantidades.merge(Integer.valueOf(fila.getTratamiento()), cantidad(fila.getCantidad()), Integer::sum);
        }
        return cantidades;
    }

    /**
     * Deja en la atención exactamente esos tratamientos y cantidades (al registrar y al corregir).
     * Se cambia en el sitio: el detalle que sigue conserva su precio (RN06) y solo cambia su cantidad;
     * el que ya no está se quita; el nuevo toma el precio actual del catálogo y debe estar activo.
     * No se borra todo para volver a insertarlo porque Hibernate inserta antes de borrar y chocaría con el
     * UNIQUE (atención, tratamiento). Al final recalcula el total, que debe ser mayor que cero (RN07).
     */
    public static void aplicar(Atencion atencion, Map<Integer, Integer> cantidades, Map<Integer, Tratamiento> catalogo) {
        Map<Integer, DetalleAtencion> quedan = new HashMap<>();
        for (DetalleAtencion d : List.copyOf(atencion.getDetalles())) {
            Integer idTratamiento = d.getTratamiento().getId();
            Integer cantidad = cantidades.get(idTratamiento);
            if (cantidad == null) {
                atencion.quitarDetalle(d);
            } else {
                d.setCantidad(cantidad);
                quedan.put(idTratamiento, d);
            }
        }
        for (Map.Entry<Integer, Integer> e : cantidades.entrySet()) {
            if (quedan.containsKey(e.getKey())) {
                continue;
            }
            Tratamiento t = catalogo.get(e.getKey());
            if (t == null || !t.isActivo()) {
                throw new ValidacionException(Map.of("filas",
                        "Uno de los tratamientos ya no está disponible (fue desactivado). Quítalo de la lista."));
            }
            DetalleAtencion nuevo = new DetalleAtencion();
            nuevo.setTratamiento(t);
            nuevo.setCantidad(e.getValue());
            nuevo.setPrecioUnitario(t.getPrecio());  // RN06: el precio de hoy queda guardado en el detalle
            atencion.agregarDetalle(nuevo);
        }
        atencion.recalcularTotal();
        if (atencion.getTotal().signum() <= 0) {
            throw new ValidacionException(Map.of("filas",
                    "El total debe ser mayor que cero: agrega al menos un tratamiento con costo."));
        }
    }
}
