package pe.odontocita.modelo;

/** PROGRAMADA puede pasar a cualquiera de los otros tres; esos ya no cambian. */
public enum EstadoCita {
    PROGRAMADA("Programada"),
    ATENDIDA("Atendida"),
    CANCELADA("Cancelada"),
    NO_ASISTIO("No asistió");

    private final String texto;

    EstadoCita(String texto) {
        this.texto = texto;
    }

    /** Para mostrarlo en las páginas: ${c.estado.texto}. */
    public String getTexto() {
        return texto;
    }

    /** RN01: solo las programadas y las atendidas ocupan la hora; canceladas e inasistencias la dejan libre. */
    public boolean isOcupaAgenda() {
        return this == PROGRAMADA || this == ATENDIDA;
    }
}
