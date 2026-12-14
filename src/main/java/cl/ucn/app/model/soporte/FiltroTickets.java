package cl.ucn.app.model.soporte;

/**
 * Criterios de búsqueda de HU10. El servicio decide el alcance (verTodos, incluirAsignados)
 * según el rol de quien consulta; el repositorio solo traduce los criterios a la consulta.
 */
public record FiltroTickets(Long actorId, boolean verTodos, boolean incluirAsignados,
                            EstadoTicket estado, PrioridadTicket prioridad, Long tecnicoId) {
}
