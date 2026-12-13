package cl.ucn.app.repository.soporte;

import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.model.soporte.PrioridadTicket;
import cl.ucn.app.model.soporte.ComentarioDetalle;
import cl.ucn.app.model.soporte.HistorialDetalle;
import cl.ucn.app.model.soporte.EstadoTicket;

import java.util.List;

public interface TicketRepository {
    Ticket guardar(Ticket ticket);

    List<Ticket> listarPendientes();

    Ticket asignarTecnico(Long ticketId, Long tecnicoId, Long administradorId);

    List<Ticket> listarAsignados(Long tecnicoId);

    Ticket iniciarResolucion(Long ticketId, Long tecnicoId);

    List<Ticket> listarEnResolucion(Long tecnicoId);

    Ticket cerrarTicket(Long ticketId, Long tecnicoId, String resolucion);

    Ticket clasificarTicket(Long ticketId, Long categoriaId, Long tecnicoId);

    Ticket definirPrioridad(Long ticketId, PrioridadTicket prioridad, Long tecnicoId);

    List<Ticket> listarTicketsParaComentarios(Long usuarioId);

    List<ComentarioDetalle> listarComentarios(Long ticketId, Long usuarioId);

    ComentarioDetalle agregarComentario(Long ticketId, String contenido, Long usuarioId);

    List<HistorialDetalle> listarHistorial(Long ticketId, Long usuarioId);

    List<Ticket> filtrar(Long usuarioId, EstadoTicket estado, PrioridadTicket prioridad, Long tecnicoId);
}
