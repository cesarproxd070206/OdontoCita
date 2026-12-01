package pe.odontocita.negocio;

import java.math.BigDecimal;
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
        validarFilas(f.getFilas(), errores);
        return errores;
    }

    /** Las filas del detalle (también las del plan): al menos una, hasta 30, cada una con tratamiento y cantidad de 1 a 32. */
    static void validarFilas(List<FormularioAtencion.Fila> filas, Map<String, String> errores) {
        if (filas.isEmpty()) {
            errores.put("filas", "Agrega al menos un tratamiento.");
            return;
        }
        if (filas.size() > MAX_FILAS) {
            errores.put("filas", "Son demasiadas filas (máximo " + MAX_FILAS + ").");
            return;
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
            return;
        }
        for (int total : cantidades(filas).values()) {
            if (total > MAX_CANTIDAD) {
                errores.put("filas", "Un mismo tratamiento no puede pasar de " + MAX_CANTIDAD
                        + " en total (las filas repetidas se suman).");
                break;
            }
        }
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
        return cantidades(f.getFilas());
    }

    public static Map<Integer, Integer> cantidades(List<FormularioAtencion.Fila> filas) {
        Map<Integer, Integer> cantidades = new LinkedHashMap<>();
        for (FormularioAtencion.Fila fila : filas) {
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
        aplicar(atencion, cantidades, catalogo, null);
    }

    /**
     * Igual, pero dentro de un plan: los tratamientos nuevos toman el precio guardado en el plan (no el de hoy)
     * y no importa si después se desactivaron en el catálogo, porque el plan ya los incluía.
     */
    public static void aplicar(Atencion atencion, Map<Integer, Integer> cantidades, Map<Integer, Tratamiento> catalogo,
                               Map<Integer, BigDecimal> preciosPlan) {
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
            BigDecimal precioPlan = preciosPlan == null ? null : preciosPlan.get(e.getKey());
            if (preciosPlan != null && (t == null || precioPlan == null)) {
                throw new ValidacionException(Map.of("filas", "Uno de los tratamientos no está en el plan. Quítalo de la lista."));
            }
            if (preciosPlan == null && (t == null || !t.isActivo())) {
                throw new ValidacionException(Map.of("filas",
                        "Uno de los tratamientos ya no está disponible (fue desactivado). Quítalo de la lista."));
            }
            DetalleAtencion nuevo = new DetalleAtencion();
            nuevo.setTratamiento(t);
            nuevo.setCantidad(e.getValue());
            // RN06: queda guardado el precio de hoy (o el del plan, si la atención es del plan)
            nuevo.setPrecioUnitario(precioPlan != null ? precioPlan : t.getPrecio());
            atencion.agregarDetalle(nuevo);
        }
        atencion.recalcularTotal();
        if (atencion.getTotal().signum() <= 0) {
            throw new ValidacionException(Map.of("filas",
                    "El total debe ser mayor que cero: agrega al menos un tratamiento con costo."));
        }
    }
}
