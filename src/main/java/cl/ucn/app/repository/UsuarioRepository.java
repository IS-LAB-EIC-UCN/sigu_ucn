package cl.ucn.app.repository;

import cl.ucn.app.model.Usuario;

import java.util.List;

public interface UsuarioRepository {

    Usuario findByCorreo(String correo);

    void save(Usuario usuario);

    Usuario findById(Long id);

    List<Usuario> findAll();
}