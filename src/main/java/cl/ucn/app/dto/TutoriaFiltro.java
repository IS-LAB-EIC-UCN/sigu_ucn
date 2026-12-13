package cl.ucn.app.dto;

import cl.ucn.app.exception.ValidationException;

import java.time.LocalDate;

public record TutoriaFiltro(Long asignaturaId, Long tutorId, LocalDate fecha) {

    public static TutoriaFiltro vacio() {
        return new TutoriaFiltro(null, null, null);
    }

    public static TutoriaFiltro desde(String asignaturaId, String tutorId, String fecha) {
        return new TutoriaFiltro(leerLong(asignaturaId), leerLong(tutorId), leerFecha(fecha));
    }

    public String fechaTexto() {
        return fecha == null ? "" : fecha.toString();
    }

    private static Long leerLong(String valor) {
        try {
            if (valor == null || valor.isBlank()) {
                return null;
            }
            long id = Long.parseLong(valor.trim());
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException e) {
            throw new ValidationException(null, "El filtro debe ser un número.");
        }
        throw new ValidationException(null, "El filtro debe ser un número positivo.");
    }

    private static LocalDate leerFecha(String valor) {
        try {
            if (valor == null || valor.isBlank()) {
                return null;
            }
            LocalDate fecha = LocalDate.parse(valor.trim());
            if (fecha.getYear() < 1 || fecha.getYear() > 9999) {
                throw new ValidationException("fecha", "El año de la fecha no es válido.");
            }
            return fecha;
        } catch (java.time.format.DateTimeParseException e) {
            throw new ValidationException("fecha", "La fecha del filtro no es válida.");
        }
    }
}
