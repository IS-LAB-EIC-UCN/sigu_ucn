package cl.ucn.app.repository.soporte;

import cl.ucn.app.model.soporte.PrioridadTicket;
import cl.ucn.app.model.soporte.Ticket;

/** Categoría y prioridad de un ticket (HU07, HU08). */
public interface ClasificacionRepository {
    Ticket clasificarTicket(Long ticketId, Long categoriaId, Long tecnicoId);

    Ticket definirPrioridad(Long ticketId, PrioridadTicket prioridad, Long tecnicoId);
}
