package pe.odontocita.modelo;

/** Estado de cobro de una atención. */
public enum EstadoPago {
    PENDIENTE("Por cobrar"),
    PAGADA("Pagada"),
    /** Hecha dentro de un plan de tratamiento: la paga el plan en cuotas, no se cobra aparte. */
    CUBIERTA("Cubierta por plan");

    private final String texto;

    EstadoPago(String texto) {
        this.texto = texto;
    }

    /** Para mostrarlo en las páginas: ${a.estadoPago.texto}. */
    public String getTexto() {
        return texto;
    }
}
