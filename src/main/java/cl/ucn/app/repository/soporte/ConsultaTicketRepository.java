package cl.ucn.app.repository.soporte;

import cl.ucn.app.model.soporte.FiltroTickets;
import cl.ucn.app.model.soporte.Ticket;

import java.util.List;

/** Búsqueda de tickets por estado, prioridad o técnico (HU10). */
public interface ConsultaTicketRepository {
    List<Ticket> filtrar(FiltroTickets filtro);
}
