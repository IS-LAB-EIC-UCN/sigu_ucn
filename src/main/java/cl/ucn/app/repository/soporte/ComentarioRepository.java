package cl.ucn.app.repository.soporte;

import cl.ucn.app.model.soporte.ComentarioDetalle;
import cl.ucn.app.model.soporte.Ticket;

import java.util.List;

/** Comentarios de un ticket (HU04). */
public interface ComentarioRepository {
    List<Ticket> listarTicketsParaComentarios(Long usuarioId, boolean incluirAsignados);

    List<ComentarioDetalle> listarComentarios(Long ticketId, Long usuarioId);

    ComentarioDetalle agregarComentario(Long ticketId, String contenido, Long usuarioId);
}
