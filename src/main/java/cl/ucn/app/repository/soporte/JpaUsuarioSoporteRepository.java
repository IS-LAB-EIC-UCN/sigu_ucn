package cl.ucn.app.repository.soporte;

import cl.ucn.app.model.Rol;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.repository.UsuarioRepository;

import java.util.Objects;

public class JpaUsuarioSoporteRepository implements BuscadorUsuarios, RegistroUsuarioRepository {
    private final UsuarioRepository usuarios;

    public JpaUsuarioSoporteRepository(UsuarioRepository usuarios) {
        this.usuarios = Objects.requireNonNull(usuarios);
    }

    @Override
    public Usuario buscarPorId(Long id) {
        return usuarios.findById(id);
    }

    @Override
    public boolean existeRutOCorreo(String rut, String correo) {
        return usuarios.existsByRutOrCorreo(rut, correo);
    }

    @Override
    public Rol buscarRol(String nombre) {
        return usuarios.findRoleByName(nombre);
    }

    @Override
    public void guardar(Usuario usuario) {
        usuarios.save(usuario);
    }
}
