package cl.ucn.app.dto;

import cl.ucn.app.model.EstadoInscripcion;
import cl.ucn.app.model.InscripcionTutoria;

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

    public boolean canceladaPorTutor() {
        return estado() == EstadoInscripcion.CANCELADA && inscripcion.getMotivoCancelacion() == null;
    }

    public String motivo() {
        return canceladaPorTutor() ? inscripcion.getTutoria().getMotivoCancelacion() : inscripcion.getMotivoCancelacion();
    }

    public EstadoInscripcion estado() {
        return inscripcion.getEstado();
    }
}
