package cl.ucn.app.service;

import cl.ucn.app.dto.ReservaAgenda;
import cl.ucn.app.dto.TutoriaDetalle;
import cl.ucn.app.exception.ForbiddenException;
import cl.ucn.app.model.EstadoInscripcion;
import cl.ucn.app.model.EstadoTutoria;
import cl.ucn.app.model.Estudiante;
import cl.ucn.app.model.InscripcionTutoria;
import cl.ucn.app.model.Tutoria;
import cl.ucn.app.repository.EstudianteRepository;
import cl.ucn.app.repository.InscripcionTutoriaRepository;
import cl.ucn.app.repository.TutoriaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class AgendaService {

    private final EstudianteRepository estudianteRepository;
    private final InscripcionTutoriaRepository inscripcionRepository;
    private final TutoriaRepository tutoriaRepository;

    public AgendaService(EstudianteRepository estudianteRepository,
                         InscripcionTutoriaRepository inscripcionRepository,
                         TutoriaRepository tutoriaRepository) {
        this.estudianteRepository = estudianteRepository;
        this.inscripcionRepository = inscripcionRepository;
        this.tutoriaRepository = tutoriaRepository;
    }

    public List<InscripcionTutoria> agendaEstudiante(Long usuarioId) {
        Estudiante estudiante = estudianteRepository.findByUsuarioId(usuarioId)
                .orElseThrow(() -> new ForbiddenException("Tu cuenta no tiene un perfil de estudiante en Tutorías."));
        return inscripcionRepository.findByEstudianteId(estudiante.getId());
    }

    public List<Tutoria> agendaTutor(Long tutorId) {
        return tutoriaRepository.findByTutorId(tutorId);
    }

    public List<ReservaAgenda> reservas(Long usuarioId, boolean historial, LocalDateTime ahora) {
        List<InscripcionTutoria> inscripciones = agendaEstudiante(usuarioId).stream()
                .filter(i -> corresponde(i, historial, ahora))
                .toList();
        Map<Long, Long> inscritos = inscripcionRepository.contarActivasPorTutorias(
                inscripciones.stream().map(i -> i.getTutoria().getId()).distinct().toList());
        List<ReservaAgenda> reservas = inscripciones.stream()
                .map(i -> new ReservaAgenda(i, new TutoriaDetalle(i.getTutoria(),
                        inscritos.getOrDefault(i.getTutoria().getId(), 0L))))
                .toList();
        return historial ? reservas.reversed() : reservas;
    }

    private boolean corresponde(InscripcionTutoria reserva, boolean historial, LocalDateTime ahora) {
        Tutoria tutoria = reserva.getTutoria();
        if (historial) {
            return reserva.getEstado() == EstadoInscripcion.CANCELADA
                    || tutoria.getEstado() != EstadoTutoria.PUBLICADA;
        }
        // El aviso de cancelación del tutor se mantiene en la agenda hasta el fin previsto.
        if (tutoria.getEstado() == EstadoTutoria.CANCELADA) {
            return tutoria.getFin().isAfter(ahora)
                    && reserva.getMotivoCancelacion() == null;
        }
        return tutoria.getEstado() == EstadoTutoria.PUBLICADA && reserva.getEstado() == EstadoInscripcion.RESERVADA;
    }

    public List<TutoriaDetalle> publicaciones(Long tutorId, boolean historial, LocalDateTime ahora) {
        List<Tutoria> tutorias = agendaTutor(tutorId);
        Map<Long, Long> inscritos = inscripcionRepository.contarActivasPorTutorias(
                tutorias.stream().map(Tutoria::getId).toList());
        List<TutoriaDetalle> publicaciones = tutorias.stream()
                .map(t -> new TutoriaDetalle(t, inscritos.getOrDefault(t.getId(), 0L)))
                .filter(t -> historial == (t.tutoria().getEstado() != EstadoTutoria.PUBLICADA
                        || t.finalizadaSinInscritos(ahora)))
                .toList();
        return historial ? publicaciones.reversed() : publicaciones;
    }
}
