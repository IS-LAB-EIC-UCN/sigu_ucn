package cl.ucn.app.dto;

import cl.ucn.app.model.EstadoInscripcion;
import cl.ucn.app.model.InscripcionTutoria;

/**
 * Vista de agenda para una reserva: conserva la inscripción original para el formulario de
 * cancelación y expone la tutoría a través de {@link TutoriaDetalle} para usar el mismo formato
 * de fecha y horario que el listado y el detalle.
 */
public record ReservaAgenda(InscripcionTutoria inscripcion, TutoriaDetalle tutoria) {

    public Long id() {
        return inscripcion.getId();
    }

    public String asignaturaTexto() {
        return tutoria.asignaturaTexto();
    }

    public String fechaTexto() {
        return tutoria.fechaTexto();
    }

    public String horarioTexto() {
        return tutoria.horarioTexto();
    }

    public EstadoInscripcion estado() {
        return inscripcion.getEstado();
    }
}
