package cl.ucn.app.repository.soporte;

import cl.ucn.app.model.soporte.Ticket;

import java.util.List;

/** Trabajo del técnico sobre sus tickets: iniciar resolución y cerrar (HU03, HU05). */
public interface ResolucionRepository {
    List<Ticket> listarAsignados(Long tecnicoId);

    List<Ticket> listarEnResolucion(Long tecnicoId);

    Ticket iniciarResolucion(Long ticketId, Long tecnicoId);

    Ticket cerrarTicket(Long ticketId, Long tecnicoId, String resolucion);
}
