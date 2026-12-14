package cl.ucn.app.controller.soporte;

import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.service.soporte.ResolucionService;
import io.javalin.http.Context;

import java.util.Map;
import java.util.Objects;

import static cl.ucn.app.controller.soporte.SoporteHttp.*;

/** HU03 y HU05: el técnico inicia la resolución y cierra sus tickets. */
public class ResolucionController {
    private final ResolucionService resolucion;

    record CierreRequest(String resolucion) {}

    public ResolucionController(ResolucionService resolucion) {
        this.resolucion = Objects.requireNonNull(resolucion);
    }

    public void listarAsignados(Context ctx) {
        if (!validarSesion(ctx)) return;
        ejecutar(ctx, () -> responderOk(ctx, "Tickets asignados.",
                resumen(resolucion.listarAsignados(usuarioId(ctx)))));
    }

    public void listarEnResolucion(Context ctx) {
        if (!validarSesion(ctx)) return;
        ejecutar(ctx, () -> responderOk(ctx, "Tickets en resolución.",
                resumen(resolucion.listarEnResolucion(usuarioId(ctx)))));
    }

    public void iniciarResolucion(Context ctx) {
        if (!validarEscritura(ctx)) return;
        ejecutar(ctx, () -> {
            Ticket ticket = resolucion.iniciarResolucion(leerId(ctx), usuarioId(ctx));
            responderOk(ctx, "El ticket ahora está en resolución.",
                    Map.of("id", ticket.getId(), "estado", ticket.getEstado().name()));
        });
    }

    public void cerrarTicket(Context ctx) {
        if (!validarEscritura(ctx)) return;
        ejecutar(ctx, () -> {
            Long id = leerId(ctx);
            CierreRequest solicitud = leerCuerpo(ctx, CierreRequest.class);
            Ticket ticket = resolucion.cerrarTicket(id, usuarioId(ctx), solicitud.resolucion());
            responderOk(ctx, "Ticket cerrado correctamente.",
                    Map.of("id", ticket.getId(), "estado", ticket.getEstado().name()));
        });
    }
}
