package cl.ucn.app.service.soporte;

import cl.ucn.app.model.soporte.EstadoTicket;
import cl.ucn.app.model.soporte.FiltroTickets;
import cl.ucn.app.model.soporte.PrioridadTicket;
import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.repository.soporte.ConsultaTicketRepository;

import java.util.List;
import java.util.Objects;

import static cl.ucn.app.service.soporte.ValidacionesSoporte.validarId;

/**
 * HU10: filtra tickets por estado, prioridad o técnico. Aquí se decide qué tickets
 * puede ver cada rol: el administrador todos, el técnico los propios y los asignados,
 * el solicitante solo los propios (RN07).
 */
public class ConsultaTicketService {
    private final ConsultaTicketRepository tickets;
    private final AutorizacionSoporte autorizacion;

    public ConsultaTicketService(ConsultaTicketRepository tickets, AutorizacionSoporte autorizacion) {
        this.tickets = Objects.requireNonNull(tickets);
        this.autorizacion = Objects.requireNonNull(autorizacion);
    }

    public List<Ticket> filtrar(Long usuarioId, EstadoTicket estado, PrioridadTicket prioridad, Long tecnicoId) {
        validarId(usuarioId, "Usuario");
        if (tecnicoId != null) {
            validarId(tecnicoId, "Técnico");
        }
        FiltroTickets filtro = new FiltroTickets(usuarioId, autorizacion.esAdministrador(usuarioId),
                autorizacion.esTecnico(usuarioId), estado, prioridad, tecnicoId);
        return tickets.filtrar(filtro);
    }
}
