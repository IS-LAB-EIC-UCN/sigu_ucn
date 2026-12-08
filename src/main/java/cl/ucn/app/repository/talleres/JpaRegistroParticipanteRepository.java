package cl.ucn.app.repository.talleres;

import cl.ucn.app.config.JPAUtil;
import cl.ucn.app.model.Rol;
import cl.ucn.app.model.Usuario;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;

/** Implementación JPA del registro de participantes sobre las tablas usuarios y roles del sistema base. */
public class JpaRegistroParticipanteRepository implements RegistroParticipanteRepository {

    @Override
    public boolean existeCorreo(String correo) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Long total = em.createQuery(
                            "SELECT COUNT(u) FROM Usuario u WHERE LOWER(u.correo) = LOWER(:correo)", Long.class)
                    .setParameter("correo", correo)
                    .getSingleResult();
            return total > 0;
        } finally {
            em.close();
        }
    }

    @Override
    public Optional<Rol> findRolByNombre(String nombre) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT r FROM Rol r WHERE r.nombre = :nombre", Rol.class)
                    .setParameter("nombre", nombre)
                    .getResultStream()
                    .findFirst();
        } finally {
            em.close();
        }
    }

    @Override
    public Usuario save(Usuario usuario) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            em.persist(usuario);
            em.getTransaction().commit();
            return usuario;
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    @Override
    public List<Usuario> findByRol(String nombreRol) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery(
                            "SELECT u FROM Usuario u JOIN FETCH u.rol r WHERE r.nombre = :rol ORDER BY u.nombre",
                            Usuario.class)
                    .setParameter("rol", nombreRol)
                    .getResultList();
        } finally {
            em.close();
        }
    }
}
