package cl.ucn.app.dto.talleres;

import java.time.LocalDate;
import java.time.LocalTime;

/** Datos de entrada para registrar, editar o aprobar un taller (ya convertidos de texto). */
public record NuevoTaller(
        String nombre,
        String descripcion,
        String categoria,
        LocalDate fecha,
        LocalTime horaInicio,
        LocalTime horaFin,
        String lugar,
        Integer cupoMaximo,
        Long salaId,
        Long docenteId
) {
    /** Constructor compatible con registros simples sin sala ni docente (usado también en pruebas). */
    public NuevoTaller(String nombre, String descripcion, String categoria, LocalDate fecha,
                       LocalTime horaInicio, LocalTime horaFin, String lugar, Integer cupoMaximo) {
        this(nombre, descripcion, categoria, fecha, horaInicio, horaFin, lugar, cupoMaximo, null, null);
    }
}
