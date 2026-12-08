package cl.ucn.app.service.talleres;

import cl.ucn.app.dto.talleres.NuevoParticipante;
import cl.ucn.app.exception.ReglaNegocioException;
import cl.ucn.app.model.Rol;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.repository.talleres.RegistroParticipanteRepository;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * RF1: registro de participantes. Solo el administrador puede usarlo (no hay autorregistro).
 * Un participante es un usuario del sistema con rol ESTUDIANTE.
 */
public class ParticipanteService {

    public static final String ROL_PARTICIPANTE = "ESTUDIANTE";
    private static final Pattern FORMATO_CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int MIN_PASSWORD = 6;

    private final RegistroParticipanteRepository repository;

    public ParticipanteService(RegistroParticipanteRepository repository) {
        this.repository = repository;
    }

    public Usuario registrar(NuevoParticipante datos) {
        if (datos == null) {
            throw new ReglaNegocioException("Los datos del participante son obligatorios.");
        }
        String nombre = datos.nombre() == null ? "" : datos.nombre().trim();
        String correo = datos.correo() == null ? "" : datos.correo().trim().toLowerCase(Locale.ROOT);
        String password = datos.password() == null ? "" : datos.password();

        if (nombre.isEmpty()) {
            throw new ReglaNegocioException("El nombre del participante es obligatorio.");
        }
        if (nombre.length() > 100) {
            throw new ReglaNegocioException("El nombre no puede superar los 100 caracteres.");
        }
        if (correo.isEmpty() || correo.length() > 120 || !FORMATO_CORREO.matcher(correo).matches()) {
            throw new ReglaNegocioException("El correo no tiene un formato válido.");
        }
        if (password.length() < MIN_PASSWORD) {
            throw new ReglaNegocioException("La contraseña debe tener al menos " + MIN_PASSWORD + " caracteres.");
        }
        if (repository.existeCorreo(correo)) {
            throw new ReglaNegocioException("Ya existe un usuario registrado con el correo " + correo + ".");
        }
        Rol rol = repository.findRolByNombre(ROL_PARTICIPANTE)
                .orElseThrow(() -> new IllegalStateException("No existe el rol " + ROL_PARTICIPANTE + " en la base de datos."));

        // La contraseña se guarda igual que en el sistema base, porque AuthService compara en texto plano.
        return repository.save(new Usuario(nombre, correo, password, true, rol));
    }

    public List<Usuario> listarParticipantes() {
        return repository.findByRol(ROL_PARTICIPANTE);
    }
}
