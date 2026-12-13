package cl.ucn.app.service;

import cl.ucn.app.exception.ForbiddenException;
import cl.ucn.app.exception.NotFoundException;
import cl.ucn.app.model.Asignatura;
import cl.ucn.app.model.EstadoInscripcion;
import cl.ucn.app.model.EstadoTutoria;
import cl.ucn.app.model.InscripcionTutoria;
import cl.ucn.app.model.ModalidadTutoria;
import cl.ucn.app.model.Tutor;
import cl.ucn.app.model.Tutoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;

import static cl.ucn.app.service.FakesTutorias.*;
import static org.junit.jupiter.api.Assertions.*;

class GestionTutoriaServiceTest {

    private final LocalDateTime ahora = LocalDateTime.of(2026, 12, 14, 12, 0);
    private final TutoriaRepoFalso tutorias = new TutoriaRepoFalso();
    private final InscripcionRepoFalso inscripciones = new InscripcionRepoFalso();
    private final GestionTutoriaService servicio = new GestionTutoriaService(tutorias, inscripciones,
            new TransaccionFalsa(), Clock.fixed(ahora.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    private Tutoria sesion;
    private InscripcionTutoria bruno;
    private InscripcionTutoria carla;

    @BeforeEach
    void preparar() {
        Asignatura ramo = asignatura(1L, "DCCB-101");
        Tutor ana = tutor(5L, estudiante(3L, "ana@alumnos.ucn.cl"), ramo);
        sesion = conId(new Tutoria(ana, ramo, ahora.minusHours(1), ahora, ModalidadTutoria.ONLINE, null, 2), 10L);
        tutorias.tutoria = sesion;
        bruno = conId(new InscripcionTutoria(sesion, estudiante(7L, "bruno@alumnos.ucn.cl")), 11L);
        carla = conId(new InscripcionTutoria(sesion, estudiante(8L, "carla@alumnos.ucn.cl")), 12L);
        inscripciones.guardadas.add(bruno);
        inscripciones.guardadas.add(carla);
    }

    @Test
    void permiteRegistrarAlTerminarYNoSobrescribirLaAsistencia() {
        servicio.registrarAsistencia(5L, 10L, Map.of(11L, true, 12L, false));
        assertTrue(bruno.getAsistio());
        assertFalse(carla.getAsistio());
        assertEquals(EstadoTutoria.REALIZADA, sesion.getEstado());
        assertTrue(servicio.consultarAsistencia(5L, 10L).realizada());
        assertThrows(TutoriaValidacionException.class,
                () -> servicio.registrarAsistencia(5L, 10L, Map.of(11L, false, 12L, true)));
        assertTrue(bruno.getAsistio());
    }

    @Test
    void faltaUnInscritoOSeEnviaOtraInscripcion() {
        assertThrows(TutoriaValidacionException.class, () -> servicio.registrarAsistencia(5L, 10L, Map.of(11L, true)));
        assertThrows(TutoriaValidacionException.class,
                () -> servicio.registrarAsistencia(5L, 10L, Map.of(11L, true, 13L, false)));
        assertNull(bruno.getAsistio());
        assertEquals(EstadoTutoria.PUBLICADA, sesion.getEstado());
    }

    @Test
    void excluyeInscripcionesCanceladas() {
        carla.setEstado(EstadoInscripcion.CANCELADA);
        assertEquals(1, servicio.consultarAsistencia(5L, 10L).inscritos().size());
        servicio.registrarAsistencia(5L, 10L, Map.of(11L, false));
        assertFalse(bruno.getAsistio());
        assertNull(carla.getAsistio());
    }

    @Test
    void impideCerrarUnaSesionSinInscritos() {
        inscripciones.guardadas.clear();
        assertTrue(servicio.consultarAsistencia(5L, 10L).inscritos().isEmpty());
        assertThrows(TutoriaValidacionException.class, () -> servicio.registrarAsistencia(5L, 10L, Map.of()));
        assertEquals(EstadoTutoria.PUBLICADA, sesion.getEstado());
    }

    @Test
    void noAdmiteAsistenciaMientrasEstaEnCursoNiSiEstaCancelada() {
        sesion.setFin(ahora.plusMinutes(1));
        assertThrows(TutoriaValidacionException.class, () -> servicio.consultarAsistencia(5L, 10L));
        sesion.setFin(ahora);
        sesion.setEstado(EstadoTutoria.CANCELADA);
        assertThrows(TutoriaValidacionException.class,
                () -> servicio.registrarAsistencia(5L, 10L, Map.of(11L, true, 12L, true)));
    }

    @Test
    void validaPropiedadYExistenciaAntesDeMostrarOModificar() {
        assertThrows(NotFoundException.class, () -> servicio.consultarAsistencia(5L, 13L));
        assertThrows(ForbiddenException.class, () -> servicio.consultarAsistencia(6L, 10L));
        assertThrows(ForbiddenException.class, () -> servicio.registrarAsistencia(6L, 10L, Map.of()));
        assertThrows(ForbiddenException.class, () -> servicio.cancelar(6L, 10L, "Motivo"));
    }

    @Test
    void cancelaLasReservasActivasYConservaElMotivoDeLosRetirosAnteriores() {
        sesion.setInicio(ahora.plusHours(1));
        sesion.setFin(ahora.plusHours(2));
        carla.setEstado(EstadoInscripcion.CANCELADA);
        carla.setMotivoCancelacion("Certamen");
        servicio.cancelar(5L, 10L, "  Cambio de sala  ");
        assertEquals(EstadoTutoria.CANCELADA, sesion.getEstado());
        assertEquals("Cambio de sala", sesion.getMotivoCancelacion());
        assertEquals(EstadoInscripcion.CANCELADA, bruno.getEstado());
        assertEquals("Certamen", carla.getMotivoCancelacion());
        assertThrows(TutoriaValidacionException.class, () -> servicio.cancelar(5L, 10L, "Otro"));
    }

    @Test
    void soloCancelaAntesDeComenzarYConMotivoValido() {
        sesion.setInicio(ahora);
        sesion.setFin(ahora.plusHours(2));
        assertThrows(TutoriaValidacionException.class, () -> servicio.cancelar(5L, 10L, "Cambio"));
        sesion.setInicio(ahora.plusMinutes(1));
        assertThrows(TutoriaValidacionException.class, () -> servicio.cancelar(5L, 10L, "  "));
        assertThrows(TutoriaValidacionException.class, () -> servicio.cancelar(5L, 10L, "x".repeat(256)));
        assertEquals(EstadoTutoria.PUBLICADA, sesion.getEstado());
        assertEquals(EstadoInscripcion.RESERVADA, bruno.getEstado());
    }
}
