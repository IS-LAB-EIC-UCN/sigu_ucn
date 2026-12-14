package cl.ucn.app.controller;

import cl.ucn.app.service.AgendaService;
import cl.ucn.app.util.SessionUtil;
import cl.ucn.app.util.VistaUtil;
import io.javalin.http.Context;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;

public class AgendaController {

    private final AgendaService agendaService;
    private final Clock reloj;

    public AgendaController(AgendaService agendaService, Clock reloj) {
        this.agendaService = agendaService;
        this.reloj = reloj;
    }

    public void mostrar(Context ctx) {
        mostrar(ctx, false);
    }

    public void historial(Context ctx) {
        mostrar(ctx, true);
    }

    private void mostrar(Context ctx, boolean historial) {
        LocalDateTime ahora = LocalDateTime.now(reloj);
        String titulo = historial ? "Historial" : "Mi agenda";
        Map<String, Object> model = VistaUtil.modeloBase(ctx, titulo + " - SIGU-UCN");
        model.put("historial", historial);
        model.put("ahora", ahora);
        model.put("reservas", agendaService.reservas(SessionUtil.usuarioId(ctx), historial, ahora));
        model.put("tutorias", SessionUtil.esTutor(ctx)
                ? agendaService.publicaciones(SessionUtil.tutorId(ctx), historial, ahora)
                : java.util.List.of());
        model.put("mensaje", ctx.consumeSessionAttribute("tutoriasMensaje"));
        model.put("error", ctx.consumeSessionAttribute("tutoriasError"));
        ctx.render("tutorias/agenda.jte", model);
    }
}
