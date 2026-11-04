package com.odontocita.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class HorarioOdontologoData {

    private HorarioOdontologoData() {}

    public record Franja(int dia, LocalTime inicio, LocalTime fin) {}

    public record Bloque(int id, int odontologoId, byte dia, LocalTime inicio, LocalTime fin, boolean activo) {
        public Franja franja() {
            return new Franja(dia, inicio, fin);
        }
    }

    public record Dia(int numero, List<Bloque> bloques) {
        public Dia {
            bloques = List.copyOf(bloques);
        }
    }

    public record CitaProtegida(int id, LocalDate fecha, LocalTime inicio, LocalTime fin) {}
}

