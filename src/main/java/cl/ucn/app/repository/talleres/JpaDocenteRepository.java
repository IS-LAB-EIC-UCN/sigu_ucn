package cl.ucn.app.repository.talleres;

import cl.ucn.app.config.JPAUtil;
import cl.ucn.app.model.Usuario;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;

/** Implementación JPA para consultar usuarios con rol DOCENTE sobre la tabla usuarios. */
public class JpaDocenteRepository implements DocenteRepository {

    private static final String ROL_DOCENTE = "DOCENTE";

    @Override
    public List<Usuario> findDocentesActivos() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery(
                            "SELECT u FROM Usuario u JOIN FETCH u.rol r WHERE r.nombre = :rol AND u.activo = true ORDER BY u.nombre",
                            Usuario.class)
                    .setParameter("rol", ROL_DOCENTE)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    @Override
    public Optional<Usuario> findDocenteById(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery(
                            "SELECT u FROM Usuario u JOIN FETCH u.rol r WHERE u.id = :id AND r.nombre = :rol",
                            Usuario.class)
                    .setParameter("id", id)
                    .setParameter("rol", ROL_DOCENTE)
                    .getResultStream()
                    .findFirst();
        } finally {
            em.close();
        }
    }
}
