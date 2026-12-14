package cl.ucn.app.controller.soporte;

import cl.ucn.app.model.Usuario;
import cl.ucn.app.service.soporte.RegistroUsuarioService;
import io.javalin.http.Context;

import java.util.Map;
import java.util.Objects;

import static cl.ucn.app.controller.soporte.SoporteHttp.*;

/** HU06: registro de usuarios por el administrador. */
public class UsuarioController {
    private final RegistroUsuarioService registro;

    record UsuarioRequest(String rut, String nombre, String correo, String password, String rol) {}

    public UsuarioController(RegistroUsuarioService registro) {
        this.registro = Objects.requireNonNull(registro);
    }

    public void registrarUsuario(Context ctx) {
        if (!validarEscritura(ctx)) return;
        ejecutar(ctx, () -> {
            UsuarioRequest solicitud = leerCuerpo(ctx, UsuarioRequest.class);
            Usuario usuario = registro.registrar(usuarioId(ctx), solicitud.rut(), solicitud.nombre(),
                    solicitud.correo(), solicitud.password(), solicitud.rol());
            responderCreado(ctx, "Usuario registrado correctamente.", Map.of("id", usuario.getId(),
                    "rut", usuario.getRut(), "nombre", usuario.getNombre(), "correo", usuario.getCorreo(),
                    "rol", usuario.getRol().getNombre()));
        });
    }
}
