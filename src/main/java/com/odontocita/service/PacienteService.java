package com.odontocita.service;

import com.odontocita.dao.PacienteDao;
import com.odontocita.model.Paciente;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PacienteService {

    private static final int PAGE_SIZE = 10;
    private final PacienteDao dao;

    public PacienteService(PacienteDao dao) {
        this.dao = dao;
    }

    public Page search(String query, int page) {
        if (page < 1 || page > Integer.MAX_VALUE / PAGE_SIZE) {
            throw new IllegalArgumentException("Página inválida.");
        }
        String term = query == null ? "" : query.strip().replaceAll("\\s+", " ");
        if (term.length() > 161) {
            throw new IllegalArgumentException("La búsqueda supera los 161 caracteres.");
        }
        var patients = dao.search(term, (page - 1) * PAGE_SIZE, PAGE_SIZE + 1);
        return new Page(List.copyOf(patients.subList(0, Math.min(PAGE_SIZE, patients.size()))),
                page, patients.size() > PAGE_SIZE, term);
    }

    public Paciente find(int id) {
        return dao.find(id);
    }

    public int save(Integer id, PacienteForm form) {
        var errors = new LinkedHashMap<String, String>();
        if (!form.dni().matches("[0-9]{8}")) {
            errors.put("dni", "El DNI debe contener exactamente 8 dígitos.");
        }
        if (form.nombres().isEmpty() || form.nombres().codePointCount(0, form.nombres().length()) > 80) {
            errors.put("nombres", "Ingresa los nombres, con un máximo de 80 caracteres.");
        }
        if (form.apellidos().isEmpty() || form.apellidos().codePointCount(0, form.apellidos().length()) > 80) {
            errors.put("apellidos", "Ingresa los apellidos, con un máximo de 80 caracteres.");
        }
        if (!form.telefono().isEmpty() && (form.telefono().length() > 20
                || !form.telefono().matches("\\+?[0-9 ()-]*[0-9][0-9 ()-]*"))) {
            errors.put("telefono", "Usa hasta 20 caracteres: dígitos, espacios, paréntesis, guiones y un + inicial opcional.");
        }
        LocalDate birthDate = null;
        if (!form.fechaNacimiento().isEmpty()) {
            try {
                birthDate = LocalDate.parse(form.fechaNacimiento());
                if (birthDate.getYear() < 1000 || birthDate.isAfter(LocalDate.now())) {
                    errors.put("fechaNacimiento", "Ingresa una fecha de nacimiento válida y no futura.");
                }
            } catch (DateTimeParseException invalid) {
                errors.put("fechaNacimiento", "Ingresa una fecha de nacimiento válida.");
            }
        }
        if (!errors.isEmpty()) {
            throw new InvalidFormException(errors);
        }

        LocalDate date = birthDate;
        try {
            return dao.save(id, form.dni(), patient -> {
                patient.setDni(form.dni());
                patient.setNombres(form.nombres());
                patient.setApellidos(form.apellidos());
                patient.setTelefono(form.telefono().isEmpty() ? null : form.telefono());
                patient.setFechaNacimiento(date);
            });
        } catch (PacienteDao.DuplicateDniException duplicate) {
            throw new InvalidFormException(Map.of("dni", "Ya existe un paciente con este DNI."));
        }
    }

    public record Page(List<Paciente> patients, int number, boolean hasNext, String query) {
    }

    public static final class InvalidFormException extends RuntimeException {

        private final Map<String, String> errors;

        InvalidFormException(Map<String, String> errors) {
            this.errors = Map.copyOf(errors);
        }

        public Map<String, String> errors() {
            return errors;
        }
    }
}
