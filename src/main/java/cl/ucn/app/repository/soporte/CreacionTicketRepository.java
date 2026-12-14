package cl.ucn.app.repository.soporte;

import cl.ucn.app.model.soporte.Ticket;

/** Persistencia de tickets nuevos (HU01). */
public interface CreacionTicketRepository {
    Ticket guardar(Ticket ticket);
}
