package cl.ucn.app.repository.soporte;

import cl.ucn.app.config.JPAUtil;
import cl.ucn.app.model.soporte.Categoria;
import jakarta.persistence.EntityManager;
import java.util.List;

public class JpaCategoriaRepository implements CategoriaRepository{

    @Override
    public List<Categoria> listar() {
        EntityManager em = JPAUtil.getEntityManager();

        try {
            return em.createQuery(
                    "SELECT c FROM Categoria c ORDER BY c.nombre",
                            Categoria.class
            ).getResultList();
        } finally {
            em.close();
        }
    }
}
