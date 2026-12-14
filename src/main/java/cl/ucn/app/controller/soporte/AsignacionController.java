package cl.ucn.app.controller.soporte;

import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.service.soporte.AsignacionService;
import io.javalin.http.Context;

import java.util.Map;
import java.util.Objects;

import static cl.ucn.app.controller.soporte.SoporteHttp.*;

/** HU02: el administrador consulta pendientes y técnicos, y asigna tickets. */
public class AsignacionController {
    private final AsignacionService asignacion;

    record AsignacionRequest(Long tecnicoId) {}

    public AsignacionController(AsignacionService asignacion) {
        this.asignacion = Objects.requireNonNull(asignacion);
    }

    public void listarTecnicos(Context ctx) {
        if (!validarSesion(ctx)) return;
        ejecutar(ctx, () -> responderOk(ctx, "Técnicos disponibles.", asignacion.listarTecnicos(usuarioId(ctx))));
    }

    public void listarPendientes(Context ctx) {
        if (!validarSesion(ctx)) return;
        ejecutar(ctx, () -> responderOk(ctx, "Tickets pendientes.",
                resumen(asignacion.listarPendientes(usuarioId(ctx)))));
    }

    public void asignarTecnico(Context ctx) {
        if (!validarEscritura(ctx)) return;
        ejecutar(ctx, () -> {
            Long id = leerId(ctx);
            AsignacionRequest solicitud = leerCuerpo(ctx, AsignacionRequest.class);
            Ticket ticket = asignacion.asignarTecnico(id, solicitud.tecnicoId(), usuarioId(ctx));
            responderOk(ctx, "Ticket asignado correctamente.", Map.of("id", ticket.getId(),
                    "tecnicoId", solicitud.tecnicoId(), "estado", ticket.getEstado().name()));
        });
    }
}
