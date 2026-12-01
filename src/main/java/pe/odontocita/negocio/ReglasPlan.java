package pe.odontocita.negocio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import pe.odontocita.modelo.Atencion;
import pe.odontocita.modelo.CuotaPlan;
import pe.odontocita.modelo.DetalleAtencion;
import pe.odontocita.modelo.DetallePlan;
import pe.odontocita.modelo.PlanTratamiento;
import pe.odontocita.modelo.Tratamiento;

/** Reglas del plan de tratamiento sin base de datos, para probarlas con JUnit. */
public final class ReglasPlan {

    /** Como el CHECK chk_plan_cuotas de la base. */
    public static final int MAX_CUOTAS = 24;
    /** La primera cuota vence desde hoy y hasta dos meses después. */
    public static final int DIAS_MAX_PRIMERA_CUOTA = 60;
    /** El total cabe en DECIMAL(10,2). */
    static final BigDecimal TOTAL_MAXIMO = new BigDecimal("99999999.99");

    private static final Pattern CUOTAS = Pattern.compile("\\d{1,2}");

    private ReglasPlan() {
    }

    /** La forma de los datos: diagnóstico, cuotas, primer vencimiento y las filas (como en la atención). */
    public static Map<String, String> validar(FormularioPlan f, LocalDate hoy) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (f.getDiagnostico().length() > 500) {
            errores.put("diagnostico", "El diagnóstico no puede pasar de 500 caracteres.");
        }
        validarCuotas(f.getCuotas(), f.getPrimeraCuota(), hoy, 1, errores);
        ReglasAtencion.validarFilas(f.getFilas(), errores);
        return errores;
    }

    /** Pasar a cuotas una atención ya hecha solo tiene sentido desde 2 cuotas (en 1 se cobra normal). */
    public static final int MIN_CUOTAS_DESDE_ATENCION = 2;

    /** El número de cuotas (de minimo a 24) y el primer vencimiento (de hoy a 60 días). También al pasar una atención a cuotas. */
    public static void validarCuotas(String cuotas, String primeraCuota, LocalDate hoy, int minimo, Map<String, String> errores) {
        Integer n = numeroCuotas(cuotas);
        if (n == null || n < minimo) {
            errores.put("cuotas", "Escribe en cuántas cuotas se paga: de " + minimo + " a " + MAX_CUOTAS + ".");
        }
        LocalDate primera = fecha(primeraCuota);
        if (primera == null || primera.isBefore(hoy) || primera.isAfter(hoy.plusDays(DIAS_MAX_PRIMERA_CUOTA))) {
            errores.put("primeraCuota", "La primera cuota debe vencer entre hoy y dentro de " + DIAS_MAX_PRIMERA_CUOTA + " días.");
        }
    }

    /**
     * RN18: una atención por cobrar se pasa a cuotas armando un plan con sus mismos tratamientos, cantidades y precios.
     * Así «toda deuda en cuotas es un plan»: se cobra igual, con su constancia, y la atención queda cubierta.
     */
    public static PlanTratamiento desdeAtencion(Atencion atencion, int numero, LocalDate primera) {
        PlanTratamiento plan = new PlanTratamiento();
        plan.setPaciente(atencion.getCita().getPaciente());
        plan.setOdontologo(atencion.getCita().getOdontologo());
        plan.setNumeroCuotas(numero);
        for (DetalleAtencion d : atencion.getDetalles()) {
            DetallePlan copia = new DetallePlan();
            copia.setTratamiento(d.getTratamiento());
            copia.setCantidad(d.getCantidad());
            copia.setPrecioUnitario(d.getPrecioUnitario());  // el precio con que se registró la atención (RN06)
            plan.agregarDetalle(copia);
        }
        plan.recalcularTotal();
        for (CuotaPlan cuota : cuotas(plan.getTotal(), numero, primera)) {
            plan.agregarCuota(cuota);
        }
        return plan;
    }

    /** "12" -> 12 si está entre 1 y 24; si no, null. */
    public static Integer numeroCuotas(String texto) {
        if (!CUOTAS.matcher(texto).matches()) {
            return null;
        }
        int n = Integer.parseInt(texto);
        return n >= 1 && n <= MAX_CUOTAS ? n : null;
    }

    /** "2026-11-18" (como lo manda un input type=date) -> fecha, o null. */
    public static LocalDate fecha(String texto) {
        try {
            return LocalDate.parse(texto);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /**
     * Arma los tratamientos del plan nuevo con el precio de hoy del catálogo (RN06) y calcula el total.
     * Solo se aceptan tratamientos activos. Llamar después de validar.
     */
    public static void aplicar(PlanTratamiento plan, Map<Integer, Integer> cantidades, Map<Integer, Tratamiento> catalogo) {
        for (Map.Entry<Integer, Integer> e : cantidades.entrySet()) {
            Tratamiento t = catalogo.get(e.getKey());
            if (t == null || !t.isActivo()) {
                throw new ValidacionException(Map.of("filas",
                        "Uno de los tratamientos ya no está disponible (fue desactivado). Quítalo de la lista."));
            }
            DetallePlan d = new DetallePlan();
            d.setTratamiento(t);
            d.setCantidad(e.getValue());
            d.setPrecioUnitario(t.getPrecio());
            plan.agregarDetalle(d);
        }
        plan.recalcularTotal();
        if (plan.getTotal().signum() <= 0) {
            throw new ValidacionException(Map.of("filas",
                    "El total debe ser mayor que cero: agrega al menos un tratamiento con costo."));
        }
        if (plan.getTotal().compareTo(TOTAL_MAXIMO) > 0) {
            throw new ValidacionException(Map.of("filas", "El total es demasiado alto para un solo plan."));
        }
    }

    /**
     * Reparte el total en cuotas iguales, redondeando hacia abajo al céntimo; la última lleva lo que falta.
     * Así la suma de las cuotas es exactamente el total. Ejemplo: S/ 100 en 3 -> 33.33, 33.33 y 33.34.
     * La cuota n vence n-1 meses después de la primera (si ese mes no tiene el día, el último del mes).
     */
    public static List<CuotaPlan> cuotas(BigDecimal total, int numero, LocalDate primera) {
        BigDecimal base = total.divide(BigDecimal.valueOf(numero), 2, RoundingMode.DOWN);
        if (base.signum() <= 0) {
            throw new ValidacionException(Map.of("cuotas", "El total es muy pequeño para tantas cuotas: usa menos cuotas."));
        }
        List<CuotaPlan> lista = new ArrayList<>();
        for (int i = 1; i <= numero; i++) {
            BigDecimal monto = i < numero ? base : total.subtract(base.multiply(BigDecimal.valueOf(numero - 1L)));
            lista.add(new CuotaPlan(i, primera.plusMonths(i - 1L), monto));
        }
        return lista;
    }

    /**
     * Una atención dentro del plan solo lleva tratamientos del plan y, sumada a lo ya hecho,
     * no pasa de lo presupuestado. Devuelve el mensaje del primer problema, o null si está bien.
     */
    public static String revisarAtencion(Map<Integer, Integer> planificado, Map<Integer, Integer> realizado,
                                         Map<Integer, Integer> cantidades, Map<Integer, String> nombres) {
        for (Map.Entry<Integer, Integer> e : cantidades.entrySet()) {
            Integer previsto = planificado.get(e.getKey());
            if (previsto == null) {
                return "Uno de los tratamientos no está en el plan. Quítalo o registra la atención fuera del plan.";
            }
            int quedan = previsto - realizado.getOrDefault(e.getKey(), 0);
            if (e.getValue() > quedan) {
                return "Del plan solo quedan " + quedan + " de «" + nombres.getOrDefault(e.getKey(), "ese tratamiento")
                        + "» (se presupuestaron " + previsto + ").";
            }
        }
        return null;
    }

    /** Tratamiento -> cuánto queda por hacer en el plan. */
    public static Map<Integer, Integer> restante(Map<Integer, Integer> planificado, Map<Integer, Integer> realizado) {
        Map<Integer, Integer> quedan = new LinkedHashMap<>();
        for (Map.Entry<Integer, Integer> e : planificado.entrySet()) {
            quedan.put(e.getKey(), Math.max(0, e.getValue() - realizado.getOrDefault(e.getKey(), 0)));
        }
        return quedan;
    }
}
