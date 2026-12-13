package cl.ucn.app.service;

import cl.ucn.app.config.Transaccion;
import cl.ucn.app.dto.NominaTutoria;
import cl.ucn.app.exception.ForbiddenException;
import cl.ucn.app.exception.NotFoundException;
import cl.ucn.app.model.EstadoInscripcion;
import cl.ucn.app.model.EstadoTutoria;
import cl.ucn.app.model.InscripcionTutoria;
import cl.ucn.app.model.Tutoria;
import cl.ucn.app.repository.InscripcionTutoriaRepository;
import cl.ucn.app.repository.TutoriaRepository;
import jakarta.persistence.EntityManager;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class GestionTutoriaService {

    private final TutoriaRepository tutorias;
    private final InscripcionTutoriaRepository inscripciones;
    private final Transaccion transaccion;
    private final Clock reloj;

    public GestionTutoriaService(TutoriaRepository tutorias, InscripcionTutoriaRepository inscripciones,
                                 Transaccion transaccion, Clock reloj) {
        this.tutorias = tutorias;
        this.inscripciones = inscripciones;
        this.transaccion = transaccion;
        this.reloj = reloj;
    }

    public void cancelar(Long tutorId, Long tutoriaId, String motivo) {
        transaccion.ejecutarSinResultado(em -> {
            Tutoria tutoria = buscarPropia(em, tutorId, tutoriaId);
            if (tutoria.getEstado() != EstadoTutoria.PUBLICADA
                    || !tutoria.getInicio().isAfter(LocalDateTime.now(reloj))) {
                throw new TutoriaValidacionException(null, "Solo puedes cancelar tutorías publicadas que aún no comienzan.");
            }
            if (motivo == null || motivo.isBlank() || motivo.strip().length() > 255) {
                throw new TutoriaValidacionException("motivo", "Ingresa un motivo de hasta 255 caracteres.");
            }
            tutoria.setEstado(EstadoTutoria.CANCELADA);
            tutoria.setMotivoCancelacion(motivo.strip());
            // El motivo común pertenece a la tutoría. Solo los retiros individuales tienen motivo propio.
            for (InscripcionTutoria inscripcion : inscripciones.listarActivas(em, tutoriaId)) {
                inscripcion.setEstado(EstadoInscripcion.CANCELADA);
            }
        });
    }

    public NominaTutoria consultarAsistencia(Long tutorId, Long tutoriaId) {
        return transaccion.ejecutar(em -> {
            Tutoria tutoria = buscarPropia(em, tutorId, tutoriaId);
            validarFinalizada(tutoria);
            return new NominaTutoria(tutoria, inscripciones.listarActivas(em, tutoriaId));
        });
    }

    public void registrarAsistencia(Long tutorId, Long tutoriaId, Map<Long, Boolean> asistencia) {
        transaccion.ejecutarSinResultado(em -> {
            Tutoria tutoria = buscarPropia(em, tutorId, tutoriaId);
            validarFinalizada(tutoria);
            if (tutoria.getEstado() == EstadoTutoria.REALIZADA) {
                throw new TutoriaValidacionException(null, "La asistencia ya fue registrada.");
            }
            List<InscripcionTutoria> inscritos = inscripciones.listarActivas(em, tutoriaId);
            if (inscritos.isEmpty()) {
                throw new TutoriaValidacionException(null, "No hay estudiantes inscritos en esta tutoría.");
            }
            if (asistencia.size() != inscritos.size()
                    || inscritos.stream().anyMatch(i -> asistencia.get(i.getId()) == null)) {
                throw new TutoriaValidacionException("asistencia", "Marca presente o ausente para cada estudiante inscrito.");
            }
            for (InscripcionTutoria inscripcion : inscritos) {
                inscripcion.setAsistio(asistencia.get(inscripcion.getId()));
            }
            tutoria.setEstado(EstadoTutoria.REALIZADA);
        });
    }

    private Tutoria buscarPropia(EntityManager em, Long tutorId, Long tutoriaId) {
        Tutoria tutoria = tutorias.findByIdForUpdate(em, tutoriaId)
                .orElseThrow(() -> new NotFoundException("La tutoría solicitada no existe."));
        if (tutorId == null || !tutorId.equals(tutoria.getTutor().getId())) {
            throw new ForbiddenException("Solo el tutor responsable puede gestionar esta tutoría.");
        }
        return tutoria;
    }

    private void validarFinalizada(Tutoria tutoria) {
        if (tutoria.getEstado() == EstadoTutoria.CANCELADA) {
            throw new TutoriaValidacionException(null, "La tutoría fue cancelada.");
        }
        if (tutoria.getFin().isAfter(LocalDateTime.now(reloj))) {
            throw new TutoriaValidacionException(null, "La asistencia se registra al finalizar la tutoría.");
        }
    }
}
