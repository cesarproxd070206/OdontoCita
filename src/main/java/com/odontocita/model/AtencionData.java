package com.odontocita.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public final class AtencionData {

    private AtencionData() {}

    public record Resumen(int id, String paciente, String odontologo, LocalDateTime fechaHora,
            BigDecimal total, Atencion.EstadoPago estadoPago) implements Ficha {}

    public sealed interface Ficha permits Resumen, Clinica {}

    public record CitaVinculada(int id, LocalDate fecha, LocalTime inicio, LocalTime fin) {}

    public record Clinica(Resumen resumen, CitaVinculada cita, String observaciones, List<Detalle> detalles) implements Ficha {
        public Clinica {
            detalles = List.copyOf(detalles);
        }
    }

    public record Detalle(String tratamiento, int cantidad, BigDecimal precioUnitario) {
        public BigDecimal subtotal() {
            return precioUnitario.multiply(BigDecimal.valueOf(cantidad));
        }
    }

    public record CitaElegible(int id, String paciente, LocalDate fecha, LocalTime inicio, LocalTime fin) {
        public Programacion programacion() {
            return new Programacion(fecha, inicio, fin);
        }
    }

    public record Programacion(LocalDate fecha, LocalTime inicio, LocalTime fin) {}

    public record OpcionTratamiento(int id, String nombre, BigDecimal precio) {}

    public record Linea(int tratamientoId, int cantidad) {}

    public record Registro(int citaId, Programacion programacion, String observaciones, List<Linea> lineas) {}
}

