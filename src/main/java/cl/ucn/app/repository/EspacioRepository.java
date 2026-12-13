package cl.ucn.app.repository;

import cl.ucn.app.model.Espacio;

import java.util.List;

public interface EspacioRepository {

    List<Espacio> findDisponibles();

    Espacio findById(Long id);
}