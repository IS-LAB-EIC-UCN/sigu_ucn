package cl.ucn.app.repository.soporte;

import cl.ucn.app.config.JPAUtil;
import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.model.soporte.Categoria;
import cl.ucn.app.model.soporte.PrioridadTicket;
import jakarta.persistence.EntityManager;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.model.soporte.EstadoTicket;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.NoSuchElementException;

public class JpaTicketRepository implements TicketRepository {
    @Override
    public Ticket guardar(Ticket ticket) {
        EntityManager em = JPAUtil.getEntityManager();

        try {
            em.getTransaction().begin();
            em.persist(ticket);
            em.getTransaction().commit();
            return ticket;
        } catch (RuntimeException e) {
            revertir(em);
            throw e;
        } finally {
            em.close();
        }
    }

    @Override
    public List<Ticket> listarPendientes() {
        EntityManager em = JPAUtil.getEntityManager();

        try {
            return em.createQuery(
                            "SELECT t FROM Ticket t LEFT JOIN FETCH t.categoria " +
                                    "WHERE t.estado = :estado " +
                                    "AND t.tecnicoAsignado IS NULL " +
                                    "ORDER BY t.fechaCreacion ASC", Ticket.class)
                    .setParameter("estado", EstadoTicket.CREADO)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    @Override
    public Ticket asignarTecnico(Long ticketId, Long tecnicoId, Long administradorId) {
        EntityManager em = JPAUtil.getEntityManager();

        try {
            em.getTransaction().begin();
            Ticket ticket = em.find(Ticket.class, ticketId, LockModeType.PESSIMISTIC_WRITE);

            if (ticket == null) {
                throw new NoSuchElementException("El ticket no existe.");
            }

            Usuario tecnico = em.find(Usuario.class, tecnicoId);

            if (tecnico == null) {
                throw new NoSuchElementException("El técnico no existe.");
            }

            Usuario administrador = em.find(Usuario.class, administradorId);

            if (administrador == null) {
                throw new NoSuchElementException("El administrador no existe.");
            }

            ticket.asignarTecnico(tecnico, administrador);
            em.getTransaction().commit();
            return ticket;
        } catch (RuntimeException e) {
            revertir(em);
            throw e;
        } finally {
            em.close();
        }
    }

    @Override
    public List<Ticket> listarAsignados(Long tecnicoId) {
        return listarPorTecnicoYEstado(tecnicoId, EstadoTicket.ASIGNADO);
    }

    @Override
    public List<Ticket> listarEnResolucion(Long tecnicoId) {
        return listarPorTecnicoYEstado(tecnicoId, EstadoTicket.EN_RESOLUCION);
    }

    @Override
    public Ticket iniciarResolucion(Long ticketId, Long tecnicoId) {
        return modificarComoTecnico(ticketId, tecnicoId, (em, ticket, tecnico) -> ticket.iniciarResolucion(tecnico));
    }

    @Override
    public Ticket cerrarTicket(Long ticketId, Long tecnicoId, String resolucion) {
        return modificarComoTecnico(ticketId, tecnicoId, (em, ticket, tecnico) -> {
            ticket.registrarResolucion(resolucion, tecnico);
            ticket.cerrar(tecnico);
        });
    }

    @Override
    public Ticket clasificarTicket(Long ticketId, Long categoriaId, Long tecnicoId) {
        return modificarComoTecnico(ticketId, tecnicoId, (em, ticket, tecnico) -> {
            Categoria categoria = em.find(Categoria.class, categoriaId);
            if (categoria == null) {
                throw new NoSuchElementException("La categoría no existe.");
            }
            ticket.clasificar(categoria, tecnico);
        });
    }

    @Override
    public Ticket definirPrioridad(Long ticketId, PrioridadTicket prioridad, Long tecnicoId) {
        return modificarComoTecnico(ticketId, tecnicoId,
                (em, ticket, tecnico) -> ticket.definirPrioridad(prioridad, tecnico));
    }

    @FunctionalInterface
    private interface CambioTecnico {
        void aplicar(EntityManager em, Ticket ticket, Usuario tecnico);
    }

    private List<Ticket> listarPorTecnicoYEstado(Long tecnicoId, EstadoTicket estado) {
        EntityManager em = JPAUtil.getEntityManager();

        try {
            return em.createQuery(
                            "SELECT t FROM Ticket t LEFT JOIN FETCH t.categoria " +
                                    "WHERE t.tecnicoAsignado.id = :tecnicoId " +
                                    "AND t.estado = :estado " +
                                    "ORDER BY t.fechaCreacion ASC", Ticket.class)
                    .setParameter("tecnicoId", tecnicoId)
                    .setParameter("estado", estado)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    private Ticket modificarComoTecnico(Long ticketId, Long tecnicoId, CambioTecnico cambio) {
        EntityManager em = JPAUtil.getEntityManager();

        try {
            em.getTransaction().begin();
            Ticket ticket = em.find(Ticket.class, ticketId, LockModeType.PESSIMISTIC_WRITE);

            if (ticket == null) {
                throw new NoSuchElementException("El ticket no existe.");
            }

            Usuario tecnico = em.find(Usuario.class, tecnicoId);

            if (tecnico == null) {
                throw new NoSuchElementException("El técnico no existe.");
            }

            cambio.aplicar(em, ticket, tecnico);
            em.getTransaction().commit();
            return ticket;
        } catch (RuntimeException e) {
            revertir(em);
            throw e;
        } finally {
            em.close();
        }
    }

    private void revertir(EntityManager em) {
        if (em.getTransaction().isActive()) {
            em.getTransaction().rollback();
        }
    }
}