package cl.ucn.app.controller.soporte;

import cl.ucn.app.model.soporte.EstadoTicket;
import cl.ucn.app.model.soporte.PrioridadTicket;
import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.service.soporte.ConsultaTicketService;
import cl.ucn.app.service.soporte.CreacionTicketService;
import io.javalin.http.Context;

import java.util.Map;
import java.util.Objects;

import static cl.ucn.app.controller.soporte.SoporteHttp.*;

/** HU01 (crear ticket) y HU10 (filtrar tickets). */
public class TicketController {
    private final CreacionTicketService creacion;
    private final ConsultaTicketService consulta;

    public TicketController(CreacionTicketService creacion, ConsultaTicketService consulta) {
        this.creacion = Objects.requireNonNull(creacion);
        this.consulta = Objects.requireNonNull(consulta);
    }

    public void crearTicket(Context ctx) {
        if (!validarSesion(ctx) || !validarCsrf(ctx, ctx.formParam("csrfToken"))) {
            return;
        }
        ejecutar(ctx, () -> {
            Ticket ticket = creacion.crearTicket(ctx.formParam("titulo"), ctx.formParam("descripcion"),
                    usuarioId(ctx));
            responderCreado(ctx, "Ticket creado correctamente.",
                    Map.of("id", ticket.getId(), "estado", ticket.getEstado().name()));
        });
    }

    public void filtrarTickets(Context ctx) {
        if (!validarSesion(ctx)) return;
        ejecutar(ctx, () -> {
            Long tecnicoId = leerLongOpcional(ctx.queryParam("tecnicoId"), "Técnico");
            responderOk(ctx, "Tickets filtrados.", resumen(consulta.filtrar(usuarioId(ctx),
                    leerEnum(ctx.queryParam("estado"), EstadoTicket.class),
                    leerEnum(ctx.queryParam("prioridad"), PrioridadTicket.class), tecnicoId)));
        });
    }
}
