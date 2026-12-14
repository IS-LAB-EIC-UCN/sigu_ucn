package cl.ucn.app.service.soporte;

import cl.ucn.app.model.soporte.HistorialDetalle;
import cl.ucn.app.repository.soporte.HistorialRepository;

import java.util.List;
import java.util.Objects;

import static cl.ucn.app.service.soporte.ValidacionesSoporte.validarId;

/** HU09: el solicitante o el técnico asignado consulta el historial del ticket (RN07, RN08). */
public class HistorialService {
    private final HistorialRepository historial;

    public HistorialService(HistorialRepository historial) {
        this.historial = Objects.requireNonNull(historial);
    }

    public List<HistorialDetalle> listarHistorial(Long ticketId, Long usuarioId) {
        validarId(usuarioId, "Usuario");
        validarId(ticketId, "Ticket");
        return historial.listarHistorial(ticketId, usuarioId);
    }
}
