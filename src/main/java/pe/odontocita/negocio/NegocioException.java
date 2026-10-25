package pe.odontocita.negocio;

/** Una regla del negocio no se cumplió. Su mensaje se le muestra al usuario tal cual. */
public class NegocioException extends RuntimeException {

    public NegocioException(String mensaje) {
        super(mensaje);
    }
}
