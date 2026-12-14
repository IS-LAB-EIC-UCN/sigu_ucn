package cl.ucn.app.service.soporte;

import cl.ucn.app.model.soporte.Comentario;
import cl.ucn.app.model.soporte.ComentarioDetalle;
import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.repository.soporte.ComentarioRepository;

import java.util.List;
import java.util.Objects;

import static cl.ucn.app.service.soporte.ValidacionesSoporte.validarId;

/** HU04: el solicitante y el técnico asignado comentan el ticket (RN04, RN07). */
public class ComentarioService {
    private final ComentarioRepository comentarios;
    private final AutorizacionSoporte autorizacion;

    public ComentarioService(ComentarioRepository comentarios, AutorizacionSoporte autorizacion) {
        this.comentarios = Objects.requireNonNull(comentarios);
        this.autorizacion = Objects.requireNonNull(autorizacion);
    }

    public List<Ticket> listarTicketsParaComentarios(Long usuarioId) {
        validarId(usuarioId, "Usuario");
        return comentarios.listarTicketsParaComentarios(usuarioId, autorizacion.esTecnico(usuarioId));
    }

    public List<ComentarioDetalle> listarComentarios(Long ticketId, Long usuarioId) {
        validarId(usuarioId, "Usuario");
        validarId(ticketId, "Ticket");
        return comentarios.listarComentarios(ticketId, usuarioId);
    }

    public ComentarioDetalle agregarComentario(Long ticketId, String contenido, Long usuarioId) {
        validarId(usuarioId, "Usuario");
        validarId(ticketId, "Ticket");
        return comentarios.agregarComentario(ticketId, Comentario.validarContenido(contenido), usuarioId);
    }
}
