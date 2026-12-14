package cl.ucn.app.model.talleres;

/** Estados posibles de un taller (coinciden con chk_talleres_estado). */
public enum EstadoTaller {
    /** Publicado y disponible para inscripciones. */
    ACTIVO,
    /** Propuesto por un docente voluntario, esperando revisión y aprobación del administrador. */
    PENDIENTE,
    /** Cancelado o propuesta rechazada. */
    CANCELADO
}
