package cl.ucn.app.repository;

import cl.ucn.app.model.Estudiante;
import cl.ucn.app.model.Rol;
import cl.ucn.app.model.Usuario;

import java.util.Optional;

public interface RegistroRepository {

    boolean existeUsuarioConCorreo(String correo);

    Optional<Estudiante> buscarEstudiante(String correo);

    Rol buscarRol(String nombre);

    void guardar(Usuario usuario, Estudiante estudiante);
}
