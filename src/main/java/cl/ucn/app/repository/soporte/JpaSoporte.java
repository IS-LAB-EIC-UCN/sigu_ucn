package cl.ucn.app.repository.soporte;

import cl.ucn.app.config.JPAUtil;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.model.soporte.Ticket;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import java.util.NoSuchElementException;
import java.util.function.Function;

final class JpaSoporte {
    private JpaSoporte() {}

    @FunctionalInterface
    interface CambioTecnico {
        void aplicar(EntityManager em, Ticket ticket, Usuario tecnico);
    }

    static <T> T consultar(Function<EntityManager, T> consulta) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return consulta.apply(em);
        } finally {
            em.close();
        }
    }

    static <T> T enTransaccion(Function<EntityManager, T> operacion) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            T resultado = operacion.apply(em);
            em.getTransaction().commit();
            return resultado;
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    static Usuario buscarUsuarioActivo(EntityManager em, Long usuarioId) {
        Usuario actor = em.find(Usuario.class, usuarioId);
        if (actor == null || !Boolean.TRUE.equals(actor.getActivo())) {
            throw new SecurityException("El usuario no está autorizado.");
        }
        return actor;
    }

    static Ticket buscarTicket(EntityManager em, Long ticketId, LockModeType bloqueo) {
        Ticket ticket = em.find(Ticket.class, ticketId, bloqueo);
        if (ticket == null) {
            throw new NoSuchElementException("El ticket no existe.");
        }
        return ticket;
    }

    static Ticket modificarComoTecnico(Long ticketId, Long tecnicoId, CambioTecnico cambio) {
        return enTransaccion(em -> {
            Ticket ticket = buscarTicket(em, ticketId, LockModeType.PESSIMISTIC_WRITE);
            Usuario tecnico = em.find(Usuario.class, tecnicoId);
            if (tecnico == null) {
                throw new NoSuchElementException("El técnico no existe.");
            }
            cambio.aplicar(em, ticket, tecnico);
            return ticket;
        });
    }
}
