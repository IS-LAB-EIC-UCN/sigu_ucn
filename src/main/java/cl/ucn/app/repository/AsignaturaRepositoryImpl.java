package cl.ucn.app.repository;

import cl.ucn.app.config.JPAUtil;
import cl.ucn.app.config.JpaTransaccion;
import cl.ucn.app.model.Asignatura;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.NoResultException;
import jakarta.persistence.TypedQuery;

import java.util.List;
import java.util.Optional;

public class AsignaturaRepositoryImpl implements AsignaturaRepository {

    @Override
    public List<Asignatura> findAll() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Asignatura> query = em.createQuery(
                    "SELECT a FROM Asignatura a ORDER BY a.semestre, a.nombre",
                    Asignatura.class
            );
            return query.getResultList();
        } finally {
            em.close();
        }
    }

    @Override
    public Optional<Asignatura> findById(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return Optional.ofNullable(em.find(Asignatura.class, id));
        } finally {
            em.close();
        }
    }

    @Override
    public Optional<Asignatura> findByCodigo(String codigo) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Asignatura> query = em.createQuery(
                    "SELECT a FROM Asignatura a WHERE a.codigo = :codigo",
                    Asignatura.class
            );
            query.setParameter("codigo", codigo);
            return Optional.of(query.getSingleResult());
        } catch (NoResultException e) {
            return Optional.empty();
        } finally {
            em.close();
        }
    }

    @Override
    public List<Asignatura> findByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }

        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Asignatura> query = em.createQuery(
                    "SELECT a FROM Asignatura a WHERE a.id IN :ids",
                    Asignatura.class
            );
            query.setParameter("ids", ids);
            return query.getResultList();
        } finally {
            em.close();
        }
    }

    @Override
    public void save(Asignatura asignatura) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            em.persist(asignatura);
            em.getTransaction().commit();
        } catch (RuntimeException | Error e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    @Override
    public void update(Asignatura asignatura) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            em.merge(asignatura);
            em.getTransaction().commit();
        } catch (RuntimeException | Error e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    @Override
    public boolean eliminarSinVinculos(Long id) {
        return new JpaTransaccion().ejecutar(em -> {
            Asignatura asignatura = em.find(Asignatura.class, id, LockModeType.PESSIMISTIC_WRITE);
            if (asignatura == null) {
                return false;
            }
            // Evita que el borrado en cascada elimine matrículas o certificaciones.
            boolean vinculada = (boolean) em.createNativeQuery(
                            "SELECT EXISTS (SELECT 1 FROM tut_estudiante_asignaturas WHERE asignatura_id = :id) " +
                                    "OR EXISTS (SELECT 1 FROM tut_tutor_asignaturas WHERE asignatura_id = :id) " +
                                    "OR EXISTS (SELECT 1 FROM tut_tutorias WHERE asignatura_id = :id)")
                    .setParameter("id", id)
                    .getSingleResult();
            if (vinculada) {
                return false;
            }
            em.remove(asignatura);
            return true;
        });
    }
}
