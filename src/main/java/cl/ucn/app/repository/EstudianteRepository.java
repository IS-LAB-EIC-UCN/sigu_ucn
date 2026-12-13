package cl.ucn.app.repository;

import cl.ucn.app.model.Estudiante;
import cl.ucn.app.model.Asignatura;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;

public interface EstudianteRepository {

    Optional<Estudiante> findByCorreo(String correo);

    Optional<Estudiante> findByUsuarioId(Long usuarioId);

    List<Estudiante> listarEstudiantes();

    List<Asignatura> buscarAsignaturas(EntityManager em, List<Long> ids);

    Optional<Estudiante> findByUsuarioId(EntityManager em, Long usuarioId);

    boolean cursaAsignatura(EntityManager em, Long estudianteId, Long asignaturaId);
}
