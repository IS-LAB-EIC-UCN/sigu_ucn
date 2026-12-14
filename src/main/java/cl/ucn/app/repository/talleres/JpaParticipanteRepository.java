package cl.ucn.app.repository.talleres;

import cl.ucn.app.config.JPAUtil;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;

import java.util.Optional;

/**
 * Carga el usuario con su rol (JOIN FETCH) para que las reglas de inscripción
 * puedan verificar el rol sin LazyInitializationException.
 */
public class JpaParticipanteRepository implements ParticipanteRepository {

    public JpaParticipanteRepository() {
    }

    /** Constructor mantenido por compatibilidad con el cableado existente. */
    public JpaParticipanteRepository(UsuarioRepository usuarioRepository) {
    }

    @Override
    public Optional<Usuario> findById(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery(
                            "SELECT u FROM Usuario u JOIN FETCH u.rol WHERE u.id = :id",
                            Usuario.class)
                    .setParameter("id", id)
                    .getResultStream()
                    .findFirst();
        } finally {
            em.close();
        }
    }
}
