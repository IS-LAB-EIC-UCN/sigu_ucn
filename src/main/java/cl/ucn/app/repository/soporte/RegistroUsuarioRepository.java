package cl.ucn.app.repository.soporte;

import cl.ucn.app.model.Rol;
import cl.ucn.app.model.Usuario;

/** Operaciones que necesita el registro de usuarios (HU06). */
public interface RegistroUsuarioRepository {
    boolean existeRutOCorreo(String rut, String correo);

    Rol buscarRol(String nombre);

    void guardar(Usuario usuario);
}
