package pe.odontocita.modelo;

/** Medio con el que se cobró. El sistema solo lo registra; no procesa dinero (RN08). */
public enum MetodoPago {
    EFECTIVO("Efectivo", false),
    YAPE_PLIN("Yape / Plin", true),
    TARJETA("Tarjeta", true);

    private final String texto;
    private final boolean conReferencia;

    MetodoPago(String texto, boolean conReferencia) {
        this.texto = texto;
        this.conReferencia = conReferencia;
    }

    public String getTexto() {
        return texto;
    }

    /** Yape/Plin y tarjeta llevan el número de operación (igual que el CHECK chk_pago_referencia de la base). */
    public boolean isConReferencia() {
        return conReferencia;
    }
}
