package cl.ucn.app.service;

import cl.ucn.app.model.Rol;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.repository.UsuarioRepository;
import cl.ucn.app.repository.soporte.JpaPermisosSoporteRepository;
import cl.ucn.app.repository.soporte.PermisosSoporteRepository;

import java.util.Locale;
import java.util.Objects;

public class UsuarioService {
    private final UsuarioRepository usuarios;
    private final PermisosSoporteRepository permisos;

    public UsuarioService() { this(new UsuarioRepository(), new JpaPermisosSoporteRepository()); }
    public UsuarioService(UsuarioRepository usuarios, PermisosSoporteRepository permisos) {
        this.usuarios = Objects.requireNonNull(usuarios);
        this.permisos = Objects.requireNonNull(permisos);
    }

    public Usuario registrar(Long administradorId, String rut, String nombre, String correo,
                             String password, String rolNombre) {
        if (administradorId == null || !permisos.esAdministrador(administradorId))
            throw new SecurityException("Solo un administrador puede registrar usuarios.");
        rut = rut == null ? "" : rut.trim().replace(".", "").replace(" ", "").toUpperCase(Locale.ROOT);
        nombre = nombre == null ? "" : nombre.trim();
        correo = correo == null ? "" : correo.trim().toLowerCase(Locale.ROOT);
        rolNombre = rolNombre == null ? "" : rolNombre.trim().toUpperCase(Locale.ROOT);
        if (!rut.matches("[0-9]{7,8}-[0-9K]") || nombre.isBlank() || nombre.length() > 100
                || !correo.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") || correo.length() > 120
                || password == null || password.isBlank() || password.length() > 255 || rolNombre.isBlank())
            throw new IllegalArgumentException("RUT, nombre, correo, contraseña y rol deben ser válidos.");
        if (usuarios.existsByRutOrCorreo(rut, correo))
            throw new IllegalArgumentException("El RUT o correo ya está registrado.");
        Rol rol = usuarios.findRoleByName(rolNombre);
        if (rol == null) throw new IllegalArgumentException("El rol seleccionado no existe.");
        Usuario usuario = new Usuario(nombre, correo, password, true, rol);
        usuario.setRut(rut);
        usuarios.save(usuario);
        return usuario;
    }
}
