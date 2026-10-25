package pe.odontocita.negocio;

/** RN13: la cita ya tiene su atención. No se crea otra; se lleva al usuario a la que existe. */
public class AtencionYaRegistradaException extends NegocioException {

    private final int idAtencion;

    public AtencionYaRegistradaException(int idAtencion) {
        super("Esta cita ya tiene su atención registrada; no se creó otra.");
        this.idAtencion = idAtencion;
    }

    public int getIdAtencion() {
        return idAtencion;
    }
}
