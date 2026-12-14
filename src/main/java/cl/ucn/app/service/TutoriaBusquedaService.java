package cl.ucn.app.service;

import cl.ucn.app.dto.TutoriaFiltro;
import cl.ucn.app.dto.TutoriaDetalle;
import cl.ucn.app.exception.NotFoundException;
import cl.ucn.app.model.Tutoria;
import cl.ucn.app.repository.InscripcionTutoriaRepository;
import cl.ucn.app.repository.TutoriaRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class TutoriaBusquedaService {

    private final TutoriaRepository tutoriaRepository;
    private final InscripcionTutoriaRepository inscripcionRepository;
    private final Clock reloj;

    public TutoriaBusquedaService(TutoriaRepository tutoriaRepository,
                                  InscripcionTutoriaRepository inscripcionRepository, Clock reloj) {
        this.tutoriaRepository = tutoriaRepository;
        this.inscripcionRepository = inscripcionRepository;
        this.reloj = reloj;
    }

    public List<TutoriaDetalle> buscar(TutoriaFiltro filtro) {
        List<Tutoria> tutorias = tutoriaRepository.buscarDisponibles(filtro, LocalDateTime.now(reloj));
        Map<Long, Long> inscritos = inscripcionRepository.contarActivasPorTutorias(
                tutorias.stream().map(Tutoria::getId).toList());
        return tutorias.stream()
                .map(t -> new TutoriaDetalle(t, inscritos.getOrDefault(t.getId(), 0L)))
                .filter(t -> !t.sinCupos())
                .toList();
    }

    public TutoriaDetalle buscarDetalle(Long tutoriaId) {
        Tutoria tutoria = tutoriaId == null ? null : tutoriaRepository.findById(tutoriaId).orElse(null);
        if (tutoria == null) {
            throw new NotFoundException("La tutoría solicitada no existe.");
        }
        return new TutoriaDetalle(tutoria, inscripcionRepository.contarActivasPorTutoria(tutoria.getId()));
    }
}
