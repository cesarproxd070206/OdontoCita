package com.odontocita.model;

import java.time.LocalTime;
import java.util.List;

public final class OdontologoData {

    private OdontologoData() {}

    public record Datos(String nombres, String apellidos, String cop, int especialidadId) {}
    public record Registro(Datos datos, int usuarioId) {}
    public record Resumen(int id, String nombres, String apellidos, String cop,
            int especialidadId, String especialidad, boolean activo) {}
    public record Ficha(Resumen profesional, List<Bloque> horarios) {
        public Ficha {
            horarios = List.copyOf(horarios);
        }
    }
    public record Bloque(byte dia, LocalTime inicio, LocalTime fin, boolean activo) {}
    public record Opcion(int id, String nombre) {}
    public record Pagina(List<Resumen> registros, boolean siguiente) {
        public Pagina {
            registros = List.copyOf(registros);
        }
    }
}

