package pe.odontocita.negocio;

/** El usuario tiene sesión, pero ese dato no le corresponde (RN10). El Servlet responde 403. */
public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException() {
        super("Acceso denegado");
    }
}
