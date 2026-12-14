package cl.ucn.app.repository.soporte;

import cl.ucn.app.model.soporte.HistorialDetalle;

import java.util.List;

/** Consulta del historial de cambios (HU09). */
public interface HistorialRepository {
    List<HistorialDetalle> listarHistorial(Long ticketId, Long usuarioId);
}
