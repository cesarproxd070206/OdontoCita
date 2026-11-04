package com.odontocita.model;

import com.odontocita.model.HorarioOdontologoData.CitaProtegida;
import java.util.List;

public final class HorarioOdontologoException extends RuntimeException {

    public enum Motivo {
        NO_AUTORIZADO("No tiene permiso para realizar esta operación."),
        NO_ENCONTRADO("No se encontró el profesional o el bloque horario."),
        ODONTOLOGO_INACTIVO("Seleccione un odontólogo activo."),
        FRANJA_INVALIDA("Indique un día del 1 al 7 y horas válidas con inicio anterior al fin."),
        DUPLICADO("Ya existe un bloque activo idéntico."),
        REACTIVAR_EXISTENTE("Ya existe un bloque inactivo idéntico. Reactive ese bloque."),
        SOLAPAMIENTO("La franja se superpone con otro bloque activo."),
        CITAS_PROTEGIDAS("El cambio dejaría citas programadas sin cobertura."),
        CONFLICTO("Otra operación está modificando estos datos. Vuelva a consultar."),
        PERSISTENCIA("No se pudo completar la operación.");

        private final String mensaje;

        Motivo(String mensaje) {
            this.mensaje = mensaje;
        }
    }

    private final Motivo motivo;
    private final Integer bloqueExistente;
    private final List<CitaProtegida> citasAfectadas;

    public HorarioOdontologoException(Motivo motivo) {
        this(motivo, null, List.of(), null);
    }

    public HorarioOdontologoException(Motivo motivo, Throwable cause) {
        this(motivo, null, List.of(), cause);
    }

    public HorarioOdontologoException(Motivo motivo, Integer bloqueExistente, List<CitaProtegida> citasAfectadas) {
        this(motivo, bloqueExistente, citasAfectadas, null);
    }

    private HorarioOdontologoException(Motivo motivo, Integer bloqueExistente,
            List<CitaProtegida> citasAfectadas, Throwable cause) {
        super(motivo.mensaje, cause);
        this.motivo = motivo;
        this.bloqueExistente = bloqueExistente;
        this.citasAfectadas = List.copyOf(citasAfectadas);
    }

    public Motivo motivo() { return motivo; }

    public Integer bloqueExistente() { return bloqueExistente; }

    public List<CitaProtegida> citasAfectadas() { return citasAfectadas; }
}

