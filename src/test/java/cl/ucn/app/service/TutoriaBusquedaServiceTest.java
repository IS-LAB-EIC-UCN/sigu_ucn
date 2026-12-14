package cl.ucn.app.service;

import cl.ucn.app.dto.TutoriaFiltro;
import cl.ucn.app.dto.TutoriaDetalle;
import cl.ucn.app.model.Asignatura;
import cl.ucn.app.model.Tutoria;
import cl.ucn.app.repository.InscripcionTutoriaRepository;
import cl.ucn.app.repository.TutoriaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TutoriaBusquedaServiceTest {

    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-11-16T12:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 16, 12, 0);

    @Mock
    private TutoriaRepository tutoriaRepository;

    @Mock
    private InscripcionTutoriaRepository inscripcionRepository;

    @Test
    void calculaCuposYExcluyeTutoriasSinCupos() {
        Tutoria disponible = tutoria(1L, 3);
        Tutoria llena = tutoria(2L, 2);
        when(tutoriaRepository.buscarDisponibles(any(), any()))
                .thenReturn(List.of(disponible, llena));
        when(inscripcionRepository.contarActivasPorTutorias(List.of(1L, 2L))).thenReturn(Map.of(1L, 1L, 2L, 2L));

        List<TutoriaDetalle> resultado = new TutoriaBusquedaService(
                tutoriaRepository, inscripcionRepository, RELOJ)
                .buscar(new TutoriaFiltro(null, null, LocalDate.now()));

        assertEquals(1, resultado.size());
        assertEquals(2, resultado.get(0).cuposDisponibles());
    }

    @Test
    void reenviaFiltrosYLaHoraDelRelojAlRepositorio() {
        TutoriaFiltro filtro = new TutoriaFiltro(4L, 8L, LocalDate.of(2026, 11, 16));
        when(tutoriaRepository.buscarDisponibles(eq(filtro), any())).thenReturn(List.of());

        new TutoriaBusquedaService(tutoriaRepository, inscripcionRepository, RELOJ).buscar(filtro);

        // Solo se buscan tutorías posteriores a la hora del reloj inyectado.
        verify(tutoriaRepository).buscarDisponibles(filtro, AHORA);
    }

    private Tutoria tutoria(Long id, int capacidad) {
        Tutoria tutoria = new Tutoria(null,
                new Asignatura("MAT-101", "Matemática", "Ingeniería", 1),
                LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(1).plusHours(1),
                null, null, capacidad);
        try {
            Field field = Tutoria.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(tutoria, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return tutoria;
    }
}
