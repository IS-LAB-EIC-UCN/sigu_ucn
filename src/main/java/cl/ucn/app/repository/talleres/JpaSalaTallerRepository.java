package cl.ucn.app.repository.talleres;

import cl.ucn.app.config.JPAUtil;
import cl.ucn.app.model.talleres.SalaTaller;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;

/** Implementación JPA de SalaTallerRepository sobre la tabla salas_taller. */
public class JpaSalaTallerRepository implements SalaTallerRepository {

    @Override
    public List<SalaTaller> findAllOrdered() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery(
                            "SELECT s FROM SalaTaller s ORDER BY s.pabellon, s.codigo",
                            SalaTaller.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    @Override
    public Optional<SalaTaller> findById(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return Optional.ofNullable(em.find(SalaTaller.class, id));
        } finally {
            em.close();
        }
    }
}
