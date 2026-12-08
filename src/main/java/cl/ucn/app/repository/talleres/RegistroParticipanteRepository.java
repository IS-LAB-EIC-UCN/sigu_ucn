package cl.ucn.app.repository.talleres;

import cl.ucn.app.model.Rol;
import cl.ucn.app.model.Usuario;

import java.util.List;
import java.util.Optional;

/**
 * Operaciones que necesita el registro de participantes (RF1).
 * Se separa de ParticipanteRepository para que InscripcionService, que solo busca por id,
 * no dependa de métodos que no usa (principio de segregación de interfaces).
 */
public interface RegistroParticipanteRepository {

    boolean existeCorreo(String correo);

    Optional<Rol> findRolByNombre(String nombre);

    Usuario save(Usuario usuario);

    /** Usuarios con el rol indicado, ordenados por nombre. */
    List<Usuario> findByRol(String nombreRol);
}
