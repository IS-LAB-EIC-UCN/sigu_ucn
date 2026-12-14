package cl.ucn.app.repository;

import cl.ucn.app.config.JPAUtil;
import cl.ucn.app.config.JpaTransaccion;
import cl.ucn.app.model.EstadoInscripcion;
import cl.ucn.app.model.InscripcionTutoria;
import cl.ucn.app.model.Tutoria;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.NoResultException;
import jakarta.persistence.TypedQuery;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InscripcionTutoriaRepositoryImpl implements InscripcionTutoriaRepository {

    @Override
    public Optional<InscripcionTutoria> findById(EntityManager em, Long id) {
        if (id == null) {
            return Optional.empty();
        }
        // La cancelación individual y la de la sesión toman los bloqueos en el mismo orden.
        return em.createQuery("SELECT i.tutoria.id FROM InscripcionTutoria i WHERE i.id = :id", Long.class)
                .setParameter("id", id).getResultStream().findFirst()
                .flatMap(tutoriaId -> {
                    em.find(Tutoria.class, tutoriaId, LockModeType.PESSIMISTIC_WRITE);
                    return Optional.ofNullable(em.find(InscripcionTutoria.class, id));
                });
    }

    @Override
    public List<InscripcionTutoria> listarActivas(EntityManager em, Long tutoriaId) {
        return em.createQuery(
                        "SELECT i FROM InscripcionTutoria i JOIN FETCH i.estudiante e " +
                                "WHERE i.tutoria.id = :id AND i.estado = :estado ORDER BY e.nombre, e.id",
                        InscripcionTutoria.class)
                .setParameter("id", tutoriaId)
                .setParameter("estado", EstadoInscripcion.RESERVADA)
                .getResultList();
    }

    @Override
    public Optional<InscripcionTutoria> findById(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<InscripcionTutoria> query = em.createQuery(
                    "SELECT i FROM InscripcionTutoria i JOIN FETCH i.tutoria " +
                            "JOIN FETCH i.estudiante WHERE i.id = :id",
                    InscripcionTutoria.class
            );
            query.setParameter("id", id);
            return Optional.of(query.getSingleResult());
        } catch (NoResultException e) {
            return Optional.empty();
        } finally {
            em.close();
        }
    }

    @Override
    public Map<Long, Long> contarActivasPorTutorias(List<Long> tutoriaIds) {
        if (tutoriaIds.isEmpty()) {
            return Map.of();
        }
        return JpaTransaccion.leer(em -> {
            List<Object[]> filas = em.createQuery(
                            "SELECT i.tutoria.id, COUNT(i) FROM InscripcionTutoria i " +
                                    "WHERE i.estado = :estado AND i.tutoria.id IN :ids GROUP BY i.tutoria.id",
                            Object[].class)
                    .setParameter("estado", EstadoInscripcion.RESERVADA)
                    .setParameter("ids", tutoriaIds)
                    .getResultList();
            Map<Long, Long> cantidades = new HashMap<>();
            for (Object[] fila : filas) {
                cantidades.put((Long) fila[0], (Long) fila[1]);
            }
            return cantidades;
        });
    }

    @Override
    public void save(InscripcionTutoria inscripcion) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            em.persist(inscripcion);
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
    public void save(EntityManager em, InscripcionTutoria inscripcion) {
        em.persist(inscripcion);
        em.flush();
    }

    @Override
    public boolean existsByTutoriaIdAndEstudianteIdAndEstado(EntityManager em, Long tutoriaId, Long estudianteId,
                                                             EstadoInscripcion estado) {
        Long cantidad = em.createQuery(
                        "SELECT COUNT(i) FROM InscripcionTutoria i WHERE i.tutoria.id = :tutoriaId " +
                                "AND i.estudiante.id = :estudianteId AND i.estado = :estado",
                        Long.class)
                .setParameter("tutoriaId", tutoriaId)
                .setParameter("estudianteId", estudianteId)
                .setParameter("estado", estado)
                .getSingleResult();
        return cantidad > 0;
    }

    @Override
    public long contarActivasPorTutoria(EntityManager em, Long tutoriaId) {
        return em.createQuery(
                        "SELECT COUNT(i) FROM InscripcionTutoria i " +
                                "WHERE i.tutoria.id = :tutoriaId AND i.estado = :estado",
                        Long.class)
                .setParameter("tutoriaId", tutoriaId)
                .setParameter("estado", EstadoInscripcion.RESERVADA)
                .getSingleResult();
    }

    @Override
    public List<InscripcionTutoria> findByEstudianteId(Long estudianteId) {
        return JpaTransaccion.leer(em -> em.createQuery(
                        "SELECT i FROM InscripcionTutoria i JOIN FETCH i.tutoria t JOIN FETCH t.asignatura " +
                                "JOIN FETCH t.tutor tu JOIN FETCH tu.estudiante " +
                                "WHERE i.estudiante.id = :estudianteId ORDER BY t.inicio, i.id",
                        InscripcionTutoria.class)
                .setParameter("estudianteId", estudianteId)
                .getResultList());
    }
}
