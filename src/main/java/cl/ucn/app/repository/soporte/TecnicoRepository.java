package cl.ucn.app.repository.soporte;

import cl.ucn.app.model.soporte.TecnicoDisponible;

import java.util.List;

/** Técnicos activos a los que se puede asignar un ticket (HU02). */
public interface TecnicoRepository {
    List<TecnicoDisponible> listarTecnicosActivos();
}
