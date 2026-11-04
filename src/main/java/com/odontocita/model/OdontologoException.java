package com.odontocita.model;

public final class OdontologoException extends RuntimeException {

    public enum Motivo {
        NO_AUTORIZADO("No tiene permiso para realizar esta operación."),
        DATOS_INVALIDOS("Revise los datos del odontólogo."),
        NO_ENCONTRADO("No se encontró el odontólogo."),
        COP_DUPLICADO("Ya existe un odontólogo con ese COP."),
        CUENTA_NO_ELEGIBLE("Seleccione una cuenta activa con rol ODONTOLOGO."),
        CUENTA_VINCULADA("La cuenta ya está vinculada a un odontólogo."),
        ESPECIALIDAD_NO_DISPONIBLE("Seleccione una especialidad activa."),
        CITAS_PROTEGIDAS("El odontólogo tiene citas programadas futuras o en curso."),
        CONFLICTO("Los datos cambiaron durante la operación. Vuelva a consultarlos."),
        PERSISTENCIA("No se pudo completar la operación.");

        private final String mensaje;

        Motivo(String mensaje) {
            this.mensaje = mensaje;
        }
    }

    private final Motivo motivo;

    public OdontologoException(Motivo motivo) {
        this(motivo, null);
    }

    public OdontologoException(Motivo motivo, Throwable cause) {
        super(motivo.mensaje, cause);
        this.motivo = motivo;
    }

    public Motivo motivo() {
        return motivo;
    }
}

