package cl.ucn.app.repository;

import cl.ucn.app.config.JPAUtil;
import cl.ucn.app.model.Pedido;
import cl.ucn.app.model.Producto;
import cl.ucn.app.model.Usuario;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.NoResultException;
import jakarta.persistence.TypedQuery;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Function;

public class PedidoRepository implements IPedidoRepository {

    @Override
    public Pedido enTransaccion(Function<Transaccion, Pedido> operacion) {
        try (EntityManager em = JPAUtil.getEntityManager()) {
            var tx = em.getTransaction();
            tx.begin();
            try {
                Pedido resultado = operacion.apply(new TransaccionJpa(em));
                tx.commit();
                return resultado;
            } catch (RuntimeException e) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw e;
            }
        }
    }

    private record TransaccionJpa(EntityManager em) implements Transaccion {
        @Override
        public Pedido bloquearPedido(Long id) {
            return em.find(Pedido.class, id, LockModeType.PESSIMISTIC_WRITE);
        }

        @Override
        public Producto bloquearProducto(Long id) {
            Producto producto = em.find(Producto.class, id);
            if (producto != null) {
                // El detalle puede haber cargado el producto antes de obtener el bloqueo.
                em.refresh(producto, LockModeType.PESSIMISTIC_WRITE);
            }
            return producto;
        }

        @Override
        public void guardarNuevo(Pedido pedido) {
            pedido.setUsuario(em.getReference(Usuario.class, pedido.getUsuario().getId()));
            em.persist(pedido);
        }
    }

    @Override
    public Pedido findById(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Pedido> query = em.createQuery(
                    "SELECT DISTINCT p FROM Pedido p LEFT JOIN FETCH p.detalles d LEFT JOIN FETCH d.producto LEFT JOIN FETCH p.usuario WHERE p.id = :id",
                    Pedido.class);
            query.setParameter("id", id);
            return query.getSingleResult();
        } catch (NoResultException e) {
            return null;
        } finally {
            em.close();
        }
    }

    @Override
    public List<Pedido> findAll() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Pedido> query = em.createQuery(
                    "SELECT DISTINCT p FROM Pedido p LEFT JOIN FETCH p.detalles d LEFT JOIN FETCH d.producto LEFT JOIN FETCH p.usuario ORDER BY p.fecha DESC",
                    Pedido.class);
            return query.getResultList();
        } finally {
            em.close();
        }
    }

    @Override
    public List<Pedido> findByFechaBetween(LocalDateTime inicio, LocalDateTime fin) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Pedido> query = em.createQuery(
                    "SELECT DISTINCT p FROM Pedido p LEFT JOIN FETCH p.detalles d LEFT JOIN FETCH d.producto LEFT JOIN FETCH p.usuario WHERE p.fecha >= :inicio AND p.fecha <= :fin ORDER BY p.fecha DESC",
                    Pedido.class
            );
            query.setParameter("inicio", inicio);
            query.setParameter("fin", fin);
            return query.getResultList();
        } finally {
            em.close();
        }
    }
}
