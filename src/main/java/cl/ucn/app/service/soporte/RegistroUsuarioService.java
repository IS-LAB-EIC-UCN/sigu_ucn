package cl.ucn.app.service.soporte;

import cl.ucn.app.model.Rol;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.repository.soporte.RegistroUsuarioRepository;

import java.util.Locale;
import java.util.Objects;

/** HU06: el administrador registra usuarios con RUT, nombre, correo, contraseña y rol. */
public class RegistroUsuarioService {
    private final RegistroUsuarioRepository usuarios;
    private final AutorizacionSoporte autorizacion;

    public RegistroUsuarioService(RegistroUsuarioRepository usuarios, AutorizacionSoporte autorizacion) {
        this.usuarios = Objects.requireNonNull(usuarios);
        this.autorizacion = Objects.requireNonNull(autorizacion);
    }

    public Usuario registrar(Long administradorId, String rut, String nombre, String correo,
                             String password, String rolNombre) {
        if (!autorizacion.esAdministrador(administradorId))
            throw new SecurityException("Solo un administrador puede registrar usuarios.");
        rut = rut == null ? "" : rut.trim().replace(".", "").replace(" ", "").toUpperCase(Locale.ROOT);
        nombre = nombre == null ? "" : nombre.trim();
        correo = correo == null ? "" : correo.trim().toLowerCase(Locale.ROOT);
        rolNombre = rolNombre == null ? "" : rolNombre.trim().toUpperCase(Locale.ROOT);
        if (!rut.matches("[0-9]{7,8}-[0-9K]") || nombre.isBlank() || nombre.length() > 100
                || !correo.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") || correo.length() > 120
                || password == null || password.isBlank() || password.length() > 255 || rolNombre.isBlank())
            throw new IllegalArgumentException("RUT, nombre, correo, contraseña y rol deben ser válidos.");
        if (!digitoVerificadorCorrecto(rut))
            throw new IllegalArgumentException("El RUT no es válido: el dígito verificador no corresponde.");
        if (usuarios.existeRutOCorreo(rut, correo))
            throw new IllegalArgumentException("El RUT o correo ya está registrado.");
        Rol rol = usuarios.buscarRol(rolNombre);
        if (rol == null) throw new IllegalArgumentException("El rol seleccionado no existe.");
        Usuario usuario = new Usuario(nombre, correo, password, true, rol);
        usuario.setRut(rut);
        usuarios.guardar(usuario);
        return usuario;
    }

    static boolean digitoVerificadorCorrecto(String rut) {
        String cuerpo = rut.substring(0, rut.indexOf('-'));
        int suma = 0;
        int factor = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += (cuerpo.charAt(i) - '0') * factor;
            factor = factor == 7 ? 2 : factor + 1;
        }
        int resto = 11 - (suma % 11);
        char esperado = resto == 11 ? '0' : resto == 10 ? 'K' : (char) ('0' + resto);
        return rut.charAt(rut.length() - 1) == esperado;
    }
}
