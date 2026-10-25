package pe.odontocita.reporte;

/** Falló la compilación o el llenado de un reporte (un error del sistema, no del usuario). */
public class ReporteException extends RuntimeException {

    public ReporteException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
