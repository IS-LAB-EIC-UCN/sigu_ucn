package cl.ucn.app.service.soporte;

import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.repository.soporte.ResolucionRepository;

import java.util.List;
import java.util.Objects;

import static cl.ucn.app.service.soporte.ValidacionesSoporte.validarId;

/** HU03 y HU05: el técnico asignado inicia la resolución y cierra el ticket (RN02, RN03). */
public class ResolucionService {
    private final ResolucionRepository tickets;
    private final AutorizacionSoporte autorizacion;

    public ResolucionService(ResolucionRepository tickets, AutorizacionSoporte autorizacion) {
        this.tickets = Objects.requireNonNull(tickets);
        this.autorizacion = Objects.requireNonNull(autorizacion);
    }

    public List<Ticket> listarAsignados(Long tecnicoId) {
        autorizacion.exigirTecnico(tecnicoId);
        return tickets.listarAsignados(tecnicoId);
    }

    public List<Ticket> listarEnResolucion(Long tecnicoId) {
        autorizacion.exigirTecnico(tecnicoId);
        return tickets.listarEnResolucion(tecnicoId);
    }

    public Ticket iniciarResolucion(Long ticketId, Long tecnicoId) {
        autorizacion.exigirTecnico(tecnicoId);
        validarId(ticketId, "Ticket");
        return tickets.iniciarResolucion(ticketId, tecnicoId);
    }

    public Ticket cerrarTicket(Long ticketId, Long tecnicoId, String resolucion) {
        autorizacion.exigirTecnico(tecnicoId);
        validarId(ticketId, "Ticket");

        if (resolucion == null || resolucion.isBlank()) {
            throw new IllegalArgumentException("La resolución es obligatoria.");
        }

        return tickets.cerrarTicket(ticketId, tecnicoId, resolucion.trim());
    }
}
