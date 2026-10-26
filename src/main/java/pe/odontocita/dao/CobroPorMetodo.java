package pe.odontocita.dao;

import java.math.BigDecimal;
import pe.odontocita.modelo.MetodoPago;

/** Una fila del reporte de ingresos: cuántos cobros y cuánto dinero entró por un medio de pago. */
public record CobroPorMetodo(MetodoPago metodo, Long cobros, BigDecimal monto) {
}
