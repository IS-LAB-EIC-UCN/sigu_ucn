package cl.ucn.app.repository.talleres;

import cl.ucn.app.model.talleres.SalaTaller;

import java.util.List;
import java.util.Optional;

/** Acceso al catálogo de salas disponibles para talleres. */
public interface SalaTallerRepository {

    List<SalaTaller> findAllOrdered();

    Optional<SalaTaller> findById(Long id);
}
