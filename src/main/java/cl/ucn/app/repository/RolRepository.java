package cl.ucn.app.repository;

import cl.ucn.app.model.Rol;

public interface RolRepository {

    Rol findByNombre(String nombre);
}