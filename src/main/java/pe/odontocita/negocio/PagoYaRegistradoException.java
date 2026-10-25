package pe.odontocita.negocio;

/** RN13: la atención ya se cobró. No se registra otro pago; se lleva al usuario a la atención. */
public class PagoYaRegistradoException extends NegocioException {

    private final int idAtencion;

    public PagoYaRegistradoException(int idAtencion) {
        super("Esta atención ya fue cobrada; no se registró otro pago.");
        this.idAtencion = idAtencion;
    }

    public int getIdAtencion() {
        return idAtencion;
    }
}
