package cl.ucn.app.controller.soporte;

import cl.ucn.app.service.soporte.AutorizacionSoporte;
import io.javalin.http.Context;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class PaginaSoporteController {
    private final AutorizacionSoporte autorizacion;

    public PaginaSoporteController(AutorizacionSoporte autorizacion) {
        this.autorizacion = Objects.requireNonNull(autorizacion);
    }

    public void mostrarInicio(Context ctx) {
        Long usuarioId = ctx.sessionAttribute("usuarioId");
        String nombre = ctx.sessionAttribute("usuarioNombre");
        if (usuarioId == null || nombre == null) {
            ctx.redirect("/login");
            return;
        }

        String token = ctx.sessionAttribute("soporteCsrf");
        if (token == null) {
            token = UUID.randomUUID().toString();
            ctx.sessionAttribute("soporteCsrf", token);
        }

        ctx.render("soporte/index.jte", Map.of(
                "title", "Soporte Técnico - SIGU-UCN",
                "usuarioNombre", nombre,
                "csrfToken", token,
                "esAdmin", autorizacion.esAdministrador(usuarioId),
                "esTecnico", autorizacion.esTecnico(usuarioId)
        ));
    }
}
