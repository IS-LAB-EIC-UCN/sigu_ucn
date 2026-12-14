package cl.ucn.app.dto.talleres;

/** Datos que envía un docente cuando se ofrece como voluntario para dictar un taller. */
public record PropuestaTaller(
        String nombre,
        String categoria,
        String descripcion
) {
}
