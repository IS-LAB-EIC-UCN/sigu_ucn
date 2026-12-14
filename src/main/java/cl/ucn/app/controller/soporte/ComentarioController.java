package cl.ucn.app.controller.soporte;

import cl.ucn.app.service.soporte.ComentarioService;
import cl.ucn.app.service.soporte.HistorialService;
import io.javalin.http.Context;

import java.util.Objects;

import static cl.ucn.app.controller.soporte.SoporteHttp.*;

/** HU04 (comentarios) y HU09 (historial): seguimiento de un ticket por sus participantes. */
public class ComentarioController {
    private final ComentarioService comentarios;
    private final HistorialService historial;

    record ComentarioRequest(String contenido) {}

    public ComentarioController(ComentarioService comentarios, HistorialService historial) {
        this.comentarios = Objects.requireNonNull(comentarios);
        this.historial = Objects.requireNonNull(historial);
    }

    public void listarTicketsParaComentarios(Context ctx) {
        if (!validarSesion(ctx)) return;
        ejecutar(ctx, () -> responderOk(ctx, "Tickets disponibles para comentarios.",
                resumen(comentarios.listarTicketsParaComentarios(usuarioId(ctx)))));
    }

    public void listarComentarios(Context ctx) {
        if (!validarSesion(ctx)) return;
        ejecutar(ctx, () -> responderOk(ctx, "Comentarios del ticket.",
                comentarios.listarComentarios(leerId(ctx), usuarioId(ctx))));
    }

    public void agregarComentario(Context ctx) {
        if (!validarEscritura(ctx)) return;
        ejecutar(ctx, () -> {
            Long id = leerId(ctx);
            ComentarioRequest solicitud = leerCuerpo(ctx, ComentarioRequest.class);
            responderCreado(ctx, "Comentario agregado correctamente.",
                    comentarios.agregarComentario(id, solicitud.contenido(), usuarioId(ctx)));
        });
    }

    public void listarHistorial(Context ctx) {
        if (!validarSesion(ctx)) return;
        ejecutar(ctx, () -> responderOk(ctx, "Historial del ticket.",
                historial.listarHistorial(leerId(ctx), usuarioId(ctx))));
    }
}
