package cl.ucn.app.repository.soporte;

import cl.ucn.app.config.JPAUtil;
import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.model.soporte.Categoria;
import cl.ucn.app.model.soporte.PrioridadTicket;
import cl.ucn.app.model.soporte.RolesSoporte;
import cl.ucn.app.model.soporte.Comentario;
import cl.ucn.app.model.soporte.ComentarioDetalle;
import cl.ucn.app.model.soporte.HistorialTicket;
import cl.ucn.app.model.soporte.HistorialDetalle;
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

    @Override
    public List<Ticket> listarTicketsParaComentarios(Long usuarioId) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Usuario actor = buscarUsuarioActivo(em, usuarioId);
            return em.createQuery(
                            "SELECT t FROM Ticket t LEFT JOIN FETCH t.categoria " +
                                    "LEFT JOIN t.tecnicoAsignado tecnico " +
                                    "WHERE t.usuario.id = :usuarioId " +
                                    "OR (:esTecnico = true AND tecnico.id = :usuarioId) " +
                                    "ORDER BY t.fechaCreacion DESC, t.id DESC", Ticket.class)
                    .setParameter("usuarioId", usuarioId)
                    .setParameter("esTecnico", RolesSoporte.esTecnico(actor))
                    .getResultList();
        } finally {
            em.close();
        }
    }

    @Override
    public List<ComentarioDetalle> listarComentarios(Long ticketId, Long usuarioId) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            Usuario actor = buscarUsuarioActivo(em, usuarioId);
            Ticket ticket = buscarTicket(em, ticketId, LockModeType.PESSIMISTIC_READ);
            ticket.validarAccesoComentarios(actor);
            List<ComentarioDetalle> comentarios = em.createQuery(
                            "SELECT c FROM Comentario c JOIN FETCH c.autor " +
                                    "WHERE c.ticket.id = :ticketId ORDER BY c.fecha ASC, c.id ASC", Comentario.class)
                    .setParameter("ticketId", ticketId)
                    .getResultList().stream().map(ComentarioDetalle::desde).toList();
            em.getTransaction().commit();
            return comentarios;
        } catch (RuntimeException e) {
            revertir(em);
            throw e;
        } finally {
            em.close();
        }
    }

    @Override
    public ComentarioDetalle agregarComentario(Long ticketId, String contenido, Long usuarioId) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            Ticket ticket = buscarTicket(em, ticketId, LockModeType.PESSIMISTIC_WRITE);
            Usuario actor = buscarUsuarioActivo(em, usuarioId);
            Comentario comentario = ticket.agregarComentario(contenido, actor);
            em.persist(comentario);
            em.getTransaction().commit();
            return ComentarioDetalle.desde(comentario);
        } catch (RuntimeException e) {
            revertir(em);
            throw e;
        } finally {
            em.close();
        }
    }

    @Override
    public List<HistorialDetalle> listarHistorial(Long ticketId, Long usuarioId) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            Usuario actor = buscarUsuarioActivo(em, usuarioId);
            Ticket ticket = buscarTicket(em, ticketId, LockModeType.PESSIMISTIC_READ);
            ticket.validarAccesoComentarios(actor);
            List<HistorialDetalle> historial = em.createQuery(
                            "SELECT h FROM HistorialTicket h JOIN FETCH h.autor WHERE h.ticket.id = :ticketId " +
                                    "ORDER BY h.fechaCambio ASC, h.id ASC", HistorialTicket.class)
                    .setParameter("ticketId", ticketId).getResultList().stream()
                    .map(HistorialTicket::detalle).toList();
            em.getTransaction().commit();
            return historial;
        } catch (RuntimeException e) {
            revertir(em);
            throw e;
        } finally { em.close(); }
    }

    @Override
    public List<Ticket> filtrar(Long usuarioId, EstadoTicket estado, PrioridadTicket prioridad, Long tecnicoId) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Usuario actor = buscarUsuarioActivo(em, usuarioId);
            boolean admin = RolesSoporte.esAdministrador(actor);
            boolean tecnico = RolesSoporte.esTecnico(actor);
            return em.createQuery("SELECT DISTINCT t FROM Ticket t " +
                            "LEFT JOIN FETCH t.categoria LEFT JOIN FETCH t.tecnicoAsignado ta " +
                            "WHERE (:admin = true OR t.usuario.id = :actorId OR (:tecnico = true AND ta.id = :actorId)) " +
                            "AND (:estado IS NULL OR t.estado = :estado) " +
                            "AND (:prioridad IS NULL OR t.prioridad = :prioridad) " +
                            "AND (:tecnicoId IS NULL OR ta.id = :tecnicoId) " +
                            "ORDER BY t.fechaCreacion DESC, t.id DESC", Ticket.class)
                    .setParameter("admin", admin).setParameter("tecnico", tecnico)
                    .setParameter("actorId", usuarioId).setParameter("estado", estado)
                    .setParameter("prioridad", prioridad).setParameter("tecnicoId", tecnicoId)
                    .getResultList();
        } finally { em.close(); }
    }

    private Usuario buscarUsuarioActivo(EntityManager em, Long usuarioId) {
        Usuario actor = em.find(Usuario.class, usuarioId);
        if (actor == null || !Boolean.TRUE.equals(actor.getActivo())) {
            throw new SecurityException("El usuario no está autorizado.");
        }
        return actor;
    }

    private Ticket buscarTicket(EntityManager em, Long ticketId, LockModeType bloqueo) {
        Ticket ticket = em.find(Ticket.class, ticketId, bloqueo);
        if (ticket == null) {
            throw new NoSuchElementException("El ticket no existe.");
        }
        return ticket;
    }

    private Ticket modificarComoTecnico(Long ticketId, Long tecnicoId, CambioTecnico cambio) {
        EntityManager em = JPAUtil.getEntityManager();

        try {
            em.getTransaction().begin();
            Ticket ticket = buscarTicket(em, ticketId, LockModeType.PESSIMISTIC_WRITE);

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
