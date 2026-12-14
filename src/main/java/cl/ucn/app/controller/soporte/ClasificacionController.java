package cl.ucn.app.controller.soporte;

import cl.ucn.app.model.soporte.PrioridadTicket;
import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.service.soporte.ClasificacionService;
import io.javalin.http.Context;

import java.util.Map;
import java.util.Objects;

import static cl.ucn.app.controller.soporte.SoporteHttp.*;

/** HU07 y HU08: el técnico asigna categoría y prioridad. */
public class ClasificacionController {
    private final ClasificacionService clasificacion;

    record ClasificacionRequest(Long categoriaId) {}

    record PrioridadRequest(String prioridad) {}

    public ClasificacionController(ClasificacionService clasificacion) {
        this.clasificacion = Objects.requireNonNull(clasificacion);
    }

    public void listarCategorias(Context ctx) {
        if (!validarSesion(ctx)) return;
        ejecutar(ctx, () -> responderOk(ctx, "Categorías disponibles.",
                clasificacion.listarCategorias(usuarioId(ctx))));
    }

    public void clasificarTicket(Context ctx) {
        if (!validarEscritura(ctx)) return;
        ejecutar(ctx, () -> {
            Long id = leerId(ctx);
            ClasificacionRequest solicitud = leerCuerpo(ctx, ClasificacionRequest.class);
            Ticket ticket = clasificacion.clasificarTicket(id, solicitud.categoriaId(), usuarioId(ctx));
            responderOk(ctx, "Ticket clasificado correctamente.", Map.of(
                    "id", ticket.getId(), "estado", ticket.getEstado().name(),
                    "categoria", ticket.getCategoria().getNombre()));
        });
    }

    public void definirPrioridad(Context ctx) {
        if (!validarEscritura(ctx)) return;
        ejecutar(ctx, () -> {
            Long id = leerId(ctx);
            PrioridadRequest solicitud = leerCuerpo(ctx, PrioridadRequest.class);
            Ticket ticket = clasificacion.definirPrioridad(id, leerPrioridad(solicitud.prioridad()), usuarioId(ctx));
            responderOk(ctx, "Prioridad guardada correctamente.", Map.of(
                    "id", ticket.getId(), "estado", ticket.getEstado().name(),
                    "prioridad", ticket.getPrioridad().name()));
        });
    }

    private PrioridadTicket leerPrioridad(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("La prioridad es obligatoria.");
        }
        try {
            return PrioridadTicket.valueOf(valor);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("La prioridad debe ser BAJA, MEDIA, ALTA o URGENTE.");
        }
    }
}
