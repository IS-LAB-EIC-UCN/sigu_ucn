package cl.ucn.app.service;

import cl.ucn.app.config.Transaccion;
import cl.ucn.app.model.Asignatura;
import cl.ucn.app.model.Estudiante;
import cl.ucn.app.repository.EstudianteRepository;

import java.util.List;

public class MatriculaService {

    private final EstudianteRepository estudiantes;
    private final Transaccion transaccion;

    public MatriculaService(EstudianteRepository estudiantes, Transaccion transaccion) {
        this.estudiantes = estudiantes;
        this.transaccion = transaccion;
    }

    public List<Estudiante> listar() {
        return estudiantes.listarEstudiantes();
    }

    public void agregar(Long usuarioId, List<String> seleccion) {
        if (usuarioId == null) {
            throw new TutoriaValidacionException("usuarioId", "El estudiante no es válido.");
        }
        if (seleccion == null || seleccion.isEmpty()) {
            throw new TutoriaValidacionException("asignaturaIds", "Selecciona al menos una asignatura.");
        }
        List<Long> ids;
        try {
            ids = seleccion.stream().map(Long::valueOf).distinct().toList();
        } catch (NumberFormatException e) {
            throw new TutoriaValidacionException("asignaturaIds", "La selección de asignaturas no es válida.");
        }
        transaccion.ejecutarSinResultado(em -> {
            Estudiante estudiante = estudiantes.findByUsuarioId(em, usuarioId)
                    .orElseThrow(() -> new TutoriaValidacionException("usuarioId", "El estudiante no está registrado."));
            List<Asignatura> asignaturas = estudiantes.buscarAsignaturas(em, ids);
            if (asignaturas.size() != ids.size()) {
                throw new TutoriaValidacionException("asignaturaIds", "Una de las asignaturas no existe.");
            }
            if (!estudiante.getAsignaturasCursadas().addAll(asignaturas)) {
                throw new TutoriaValidacionException("asignaturaIds", "El estudiante ya cursa esas asignaturas.");
            }
        });
    }
}
