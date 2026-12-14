package cl.ucn.app.repository.soporte;

import cl.ucn.app.model.Usuario;
import cl.ucn.app.model.soporte.Comentario;
import cl.ucn.app.model.soporte.ComentarioDetalle;
import cl.ucn.app.model.soporte.Ticket;
import jakarta.persistence.LockModeType;

import java.util.List;

public class JpaComentarioRepository implements ComentarioRepository {
    @Override
    public List<Ticket> listarTicketsParaComentarios(Long usuarioId, boolean incluirAsignados) {
        return JpaSoporte.consultar(em -> {
            JpaSoporte.buscarUsuarioActivo(em, usuarioId);
            return em.createQuery(
                            "SELECT t FROM Ticket t LEFT JOIN FETCH t.categoria " +
                                    "LEFT JOIN t.tecnicoAsignado tecnico " +
                                    "WHERE t.usuario.id = :usuarioId " +
                                    "OR (:esTecnico = true AND tecnico.id = :usuarioId) " +
                                    "ORDER BY t.fechaCreacion DESC, t.id DESC", Ticket.class)
                    .setParameter("usuarioId", usuarioId)
                    .setParameter("esTecnico", incluirAsignados)
                    .getResultList();
        });
    }

    @Override
    public List<ComentarioDetalle> listarComentarios(Long ticketId, Long usuarioId) {
        return JpaSoporte.enTransaccion(em -> {
            Usuario actor = JpaSoporte.buscarUsuarioActivo(em, usuarioId);
            Ticket ticket = JpaSoporte.buscarTicket(em, ticketId, LockModeType.PESSIMISTIC_READ);
            ticket.validarAccesoComentarios(actor);
            return em.createQuery(
                            "SELECT c FROM Comentario c JOIN FETCH c.autor " +
                                    "WHERE c.ticket.id = :ticketId ORDER BY c.fecha ASC, c.id ASC", Comentario.class)
                    .setParameter("ticketId", ticketId)
                    .getResultList().stream().map(ComentarioDetalle::desde).toList();
        });
    }

    @Override
    public ComentarioDetalle agregarComentario(Long ticketId, String contenido, Long usuarioId) {
        return JpaSoporte.enTransaccion(em -> {
            Ticket ticket = JpaSoporte.buscarTicket(em, ticketId, LockModeType.PESSIMISTIC_WRITE);
            Usuario actor = JpaSoporte.buscarUsuarioActivo(em, usuarioId);
            Comentario comentario = ticket.agregarComentario(contenido, actor);
            em.persist(comentario);
            return ComentarioDetalle.desde(comentario);
        });
    }
}
