package cl.ucn.app.service;

import cl.ucn.app.model.Asignatura;
import org.junit.jupiter.api.Test;

import java.util.List;

import static cl.ucn.app.service.FakesTutorias.*;
import static org.junit.jupiter.api.Assertions.*;

class MatriculaServiceTest {

    private final EstudianteRepoFalso estudiantes = new EstudianteRepoFalso();
    private final MatriculaService servicio = new MatriculaService(estudiantes, new TransaccionFalsa());

    @Test
    void agregaSinReemplazarLasAsignaturasAnteriores() {
        estudiantes.estudiante = estudiante(3L, "bruno@alumnos.ucn.cl");
        Asignatura calculo = asignatura(1L, "DCCB-101");
        estudiantes.estudiante.getAsignaturasCursadas().add(calculo);
        estudiantes.asignaturas = List.of(calculo, asignatura(2L, "EIC-201"));

        servicio.agregar(3L, List.of("2", "2"));
        assertEquals(2, estudiantes.estudiante.getAsignaturasCursadas().size());
        assertThrows(TutoriaValidacionException.class, () -> servicio.agregar(3L, List.of("2")));
    }

    @Test
    void validaEstudianteYSeleccionCompletaAntesDeMatricular() {
        assertThrows(TutoriaValidacionException.class, () -> servicio.agregar(3L, List.of("1")));
        estudiantes.estudiante = estudiante(3L, "bruno@alumnos.ucn.cl");
        estudiantes.asignaturas = List.of(asignatura(1L, "DCCB-101"));
        assertThrows(TutoriaValidacionException.class, () -> servicio.agregar(3L, List.of()));
        assertThrows(TutoriaValidacionException.class, () -> servicio.agregar(3L, List.of("x")));
        assertThrows(TutoriaValidacionException.class, () -> servicio.agregar(3L, List.of("1", "2")));
        assertTrue(estudiantes.estudiante.getAsignaturasCursadas().isEmpty());
    }
}
