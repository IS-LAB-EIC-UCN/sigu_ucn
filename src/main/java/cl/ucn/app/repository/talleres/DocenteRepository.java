package cl.ucn.app.repository.talleres;

import cl.ucn.app.model.Usuario;

import java.util.List;
import java.util.Optional;

/** Consulta de usuarios con rol DOCENTE para asignación y propuestas de talleres (ISP). */
public interface DocenteRepository {

    List<Usuario> findDocentesActivos();

    Optional<Usuario> findDocenteById(Long id);
}
