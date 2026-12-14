package cl.ucn.app.service.soporte;

import cl.ucn.app.model.soporte.TecnicoDisponible;
import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.repository.soporte.AsignacionRepository;
import cl.ucn.app.repository.soporte.TecnicoRepository;

import java.util.List;
import java.util.Objects;

import static cl.ucn.app.service.soporte.ValidacionesSoporte.validarId;

/** HU02: el administrador asigna tickets pendientes a técnicos activos (RN06). */
public class AsignacionService {
    private final AsignacionRepository tickets;
    private final TecnicoRepository tecnicos;
    private final AutorizacionSoporte autorizacion;

    public AsignacionService(AsignacionRepository tickets, TecnicoRepository tecnicos,
                             AutorizacionSoporte autorizacion) {
        this.tickets = Objects.requireNonNull(tickets);
        this.tecnicos = Objects.requireNonNull(tecnicos);
        this.autorizacion = Objects.requireNonNull(autorizacion);
    }

    public List<TecnicoDisponible> listarTecnicos(Long administradorId) {
        autorizacion.exigirAdministrador(administradorId);
        return tecnicos.listarTecnicosActivos();
    }

    public List<Ticket> listarPendientes(Long administradorId) {
        autorizacion.exigirAdministrador(administradorId);
        return tickets.listarPendientes();
    }

    public Ticket asignarTecnico(Long ticketId, Long tecnicoId, Long administradorId) {
        autorizacion.exigirAdministrador(administradorId);
        validarId(ticketId, "Ticket");
        validarId(tecnicoId, "Técnico");

        if (!autorizacion.esTecnico(tecnicoId)) {
            throw new IllegalArgumentException("El usuario seleccionado no es un técnico activo.");
        }

        return tickets.asignarTecnico(ticketId, tecnicoId, administradorId);
    }
}
