package com.odontocita.service;

public record PacienteForm(String dni, String nombres, String apellidos, String telefono, String fechaNacimiento) {

    public PacienteForm {
        dni = clean(dni);
        nombres = clean(nombres);
        apellidos = clean(apellidos);
        telefono = clean(telefono);
        fechaNacimiento = clean(fechaNacimiento);
    }

    private static String clean(String value) {
        return value == null ? "" : value.strip();
    }
}
