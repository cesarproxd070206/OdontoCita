package pe.odontocita.modelo;

/** Estado de un plan de tratamiento. */
public enum EstadoPlan {
    /** Tiene cuotas por cobrar. */
    VIGENTE("Vigente"),
    /** Todas sus cuotas están cobradas (sus atenciones pendientes se siguen haciendo). */
    PAGADO("Pagado"),
    /** Se anuló antes de cobrar la primera cuota. */
    ANULADO("Anulado");

    private final String texto;

    EstadoPlan(String texto) {
        this.texto = texto;
    }

    /** Para mostrarlo en las páginas: ${p.estado.texto}. */
    public String getTexto() {
        return texto;
    }
}
