package cl.ucn.app.dto;

import cl.ucn.app.model.EstadoTutoria;
import cl.ucn.app.model.InscripcionTutoria;
import cl.ucn.app.model.Tutoria;

import java.util.List;

public record NominaTutoria(String asignatura, String fecha, String horario, boolean realizada,
                            List<InscripcionTutoria> inscritos) {

    public NominaTutoria(Tutoria tutoria, List<InscripcionTutoria> inscritos) {
        this(new TutoriaDetalle(tutoria, inscritos.size()), inscritos);
    }

    private NominaTutoria(TutoriaDetalle detalle, List<InscripcionTutoria> inscritos) {
        this(detalle.asignaturaTexto(), detalle.fechaTexto(), detalle.horarioTexto(),
                detalle.tutoria().getEstado() == EstadoTutoria.REALIZADA, inscritos);
    }
}
