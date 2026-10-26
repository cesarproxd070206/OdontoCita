package pe.odontocita.dao;

import java.math.BigDecimal;

/**
 * Una fila del reporte de ingresos: un tratamiento, cuántas veces se hizo y cuánto se cobró por él.
 * Es un "record": una clase solo de datos (Java crea el constructor y los métodos para leerlos).
 */
public record IngresoTratamiento(String tratamiento, Long cantidad, BigDecimal monto) {
}
