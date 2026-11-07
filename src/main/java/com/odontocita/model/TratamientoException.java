package com.odontocita.model;

public final class TratamientoException extends RuntimeException {

    public enum Motivo {
        NO_AUTORIZADO, NO_ENCONTRADO, NOMBRE_INVALIDO, DESCRIPCION_INVALIDA, PRECIO_INVALIDO,
        NOMBRE_DUPLICADO, NOMBRE_HISTORICO
    }

    private final Motivo motivo;

    public TratamientoException(Motivo motivo, String mensaje) {
        super(mensaje);
        this.motivo = motivo;
    }

    public Motivo motivo() {
        return motivo;
    }
}
