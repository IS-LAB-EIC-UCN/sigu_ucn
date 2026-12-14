package cl.ucn.app.repository.soporte;

import cl.ucn.app.model.soporte.Ticket;

import java.util.List;

/** Tickets pendientes y asignación a técnicos (HU02). */
public interface AsignacionRepository {
    List<Ticket> listarPendientes();

    Ticket asignarTecnico(Long ticketId, Long tecnicoId, Long administradorId);
}
