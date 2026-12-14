package cl.ucn.app.service;

import cl.ucn.app.dto.ReservaAgenda;
import cl.ucn.app.dto.TutoriaDetalle;
import cl.ucn.app.model.EstadoInscripcion;
import cl.ucn.app.model.EstadoTutoria;
import cl.ucn.app.model.Estudiante;
import cl.ucn.app.model.InscripcionTutoria;
import cl.ucn.app.model.ModalidadTutoria;
import cl.ucn.app.model.Tutoria;
import cl.ucn.app.repository.EstudianteRepository;
import cl.ucn.app.repository.InscripcionTutoriaRepository;
import cl.ucn.app.repository.TutoriaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AgendaServiceTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 10, 12, 0);

    @Mock
    private EstudianteRepository estudianteRepository;

    @Mock
    private InscripcionTutoriaRepository inscripcionRepository;

    @Mock
    private TutoriaRepository tutoriaRepository;

    @Test
    void agendaEstudianteConsultaSoloElEstudianteAutenticado() {
        Estudiante estudiante = estudiante(7L);
        List<InscripcionTutoria> reservas = List.of(new InscripcionTutoria());
        when(estudianteRepository.findByUsuarioId(12L)).thenReturn(Optional.of(estudiante));
        when(inscripcionRepository.findByEstudianteId(7L)).thenReturn(reservas);

        List<InscripcionTutoria> resultado = new AgendaService(
                estudianteRepository, inscripcionRepository, tutoriaRepository)
                .agendaEstudiante(12L);

        assertSame(reservas, resultado);
        verify(inscripcionRepository).findByEstudianteId(7L);
        verify(inscripcionRepository, never()).findByEstudianteId(99L);
    }

    @Test
    void agendaTutorConsultaElTutorAutenticado() {
        List<Tutoria> tutorias = List.of(new Tutoria());
        when(tutoriaRepository.findByTutorId(5L)).thenReturn(tutorias);

        assertSame(tutorias, new AgendaService(
                estudianteRepository, inscripcionRepository, tutoriaRepository)
                .agendaTutor(5L));
    }

    @Test
    void separaLaAgendaDelHistorialYMuestraElHistorialDelMasReciente() {
        InscripcionTutoria realizada = inscripcion(1L, AHORA.minusDays(3));
        realizada.getTutoria().setEstado(EstadoTutoria.REALIZADA);
        realizada.setAsistio(true);
        InscripcionTutoria proxima = inscripcion(2L, AHORA.plusDays(1));
        InscripcionTutoria retirada = inscripcion(3L, AHORA.plusDays(2));
        retirada.setEstado(EstadoInscripcion.CANCELADA);
        retirada.setMotivoCancelacion("Tengo un certamen");
        // El repositorio entrega las inscripciones en orden cronológico.
        prepararReservas(realizada, proxima, retirada);

        assertEquals(List.of(proxima), inscripciones(servicio().reservas(12L, false, AHORA)));
        assertEquals(List.of(retirada, realizada), inscripciones(servicio().reservas(12L, true, AHORA)));
    }

    @Test
    void elAvisoDeCancelacionDelTutorQuedaEnLaAgendaHastaElFinPrevisto() {
        InscripcionTutoria avisada = inscripcion(1L, AHORA.plusHours(1));
        avisada.getTutoria().setEstado(EstadoTutoria.CANCELADA);
        // Al cancelar el tutor, la inscripción no guarda un motivo propio.
        avisada.setEstado(EstadoInscripcion.CANCELADA);
        prepararReservas(avisada);

        assertEquals(List.of(avisada), inscripciones(servicio().reservas(12L, false, AHORA)));
        assertTrue(servicio().reservas(12L, false, AHORA.plusHours(3)).isEmpty());
        assertEquals(List.of(avisada), inscripciones(servicio().reservas(12L, true, AHORA.plusHours(3))));
    }

    @Test
    void lasPublicacionesTerminadasSinInscritosPasanAlHistorialYLasConInscritosEsperanAsistencia() {
        Tutoria realizada = tutoria(1L, AHORA.minusDays(2));
        realizada.setEstado(EstadoTutoria.REALIZADA);
        Tutoria sinInscritos = tutoria(2L, AHORA.minusDays(1));
        Tutoria pendiente = tutoria(3L, AHORA.minusDays(1).plusHours(2));
        Tutoria proxima = tutoria(4L, AHORA.plusDays(1));
        when(tutoriaRepository.findByTutorId(5L)).thenReturn(List.of(realizada, sinInscritos, pendiente, proxima));
        when(inscripcionRepository.contarActivasPorTutorias(any())).thenReturn(Map.of(1L, 1L, 3L, 2L));

        assertEquals(List.of(pendiente, proxima), tutorias(servicio().publicaciones(5L, false, AHORA)));
        assertEquals(List.of(sinInscritos, realizada), tutorias(servicio().publicaciones(5L, true, AHORA)));
    }

    private AgendaService servicio() {
        return new AgendaService(estudianteRepository, inscripcionRepository, tutoriaRepository);
    }

    private void prepararReservas(InscripcionTutoria... inscripciones) {
        when(estudianteRepository.findByUsuarioId(12L)).thenReturn(Optional.of(estudiante(7L)));
        when(inscripcionRepository.findByEstudianteId(7L)).thenReturn(List.of(inscripciones));
        when(inscripcionRepository.contarActivasPorTutorias(any())).thenReturn(Map.of());
    }

    private Tutoria tutoria(Long id, LocalDateTime inicio) {
        return FakesTutorias.conId(new Tutoria(null, FakesTutorias.asignatura(1L, "DCCB-101"),
                inicio, inicio.plusHours(1), ModalidadTutoria.ONLINE, null, 10), id);
    }

    private InscripcionTutoria inscripcion(Long id, LocalDateTime inicio) {
        return FakesTutorias.conId(new InscripcionTutoria(tutoria(id, inicio), estudiante(7L)), id);
    }

    private static List<InscripcionTutoria> inscripciones(List<ReservaAgenda> reservas) {
        return reservas.stream().map(ReservaAgenda::inscripcion).toList();
    }

    private static List<Tutoria> tutorias(List<TutoriaDetalle> detalles) {
        return detalles.stream().map(TutoriaDetalle::tutoria).toList();
    }

    private Estudiante estudiante(Long id) {
        Estudiante estudiante = new Estudiante(
                "estudiante@alumnos.ucn.cl", "Estudiante", "Ingeniería", 1);
        try {
            Field field = Estudiante.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(estudiante, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return estudiante;
    }
}
