package com.odontocita.model;

public final class AtencionException extends RuntimeException {

    public enum Motivo {
        NO_AUTORIZADO("No tiene permiso para realizar esta operación."),
        CITA_INEXISTENTE("La cita no existe."),
        CITA_NO_ELEGIBLE("La cita ya no está programada."),
        ATENCION_DUPLICADA("La cita ya tiene una atención."),
        PROGRAMACION_CAMBIADA("El horario de la cita cambió. Revise la programación antes de guardar."),
        TRATAMIENTO_NO_DISPONIBLE("Uno de los tratamientos no existe o está inactivo."),
        TRATAMIENTO_REPETIDO("Un tratamiento no puede aparecer más de una vez."),
        TRATAMIENTOS_REQUERIDOS("Seleccione al menos un tratamiento."),
        CANTIDAD_INVALIDA("Indique una cantidad entera positiva."),
        OBSERVACIONES_LARGAS("Las observaciones deben tener como máximo 500 caracteres."),
        IMPORTE_INVALIDO("El precio o el total está fuera del rango monetario permitido."),
        CONFLICTO("Otra operación está modificando estos datos. Vuelva a consultar la cita."),
        PERSISTENCIA("No se pudo completar la operación.");

        private final String mensaje;

        Motivo(String mensaje) {
            this.mensaje = mensaje;
        }
    }

    private final Motivo motivo;

    public AtencionException(Motivo motivo) {
        super(motivo.mensaje);
        this.motivo = motivo;
    }

    public AtencionException(Motivo motivo, Throwable cause) {
        super(motivo.mensaje, cause);
        this.motivo = motivo;
    }

    public Motivo motivo() {
        return motivo;
    }
}

