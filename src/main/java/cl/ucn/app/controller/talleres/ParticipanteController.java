package cl.ucn.app.controller.talleres;

import cl.ucn.app.dto.talleres.NuevoParticipante;
import cl.ucn.app.exception.ReglaNegocioException;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.service.talleres.ParticipanteService;
import io.javalin.http.Context;

import java.util.Map;

/** RF1: el administrador registra participantes y ve el listado. */
public class ParticipanteController extends ControladorBase {

    private final ParticipanteService participanteService;

    public ParticipanteController(ParticipanteService participanteService) {
        this.participanteService = participanteService;
    }

    /** GET /participantes (admin) */
    public void listar(Context ctx) {
        var sesion = requerirAdmin(ctx);
        if (sesion.isEmpty()) return;

        Map<String, Object> model = modeloBase(ctx, sesion.get(), "Participantes");
        model.put("participantes", participanteService.listarParticipantes());
        model.put("nombre", "");
        model.put("correo", "");
        ctx.render("talleres/participantes.jte", model);
    }

    /** POST /participantes (admin) */
    public void registrar(Context ctx) {
        var sesion = requerirAdmin(ctx);
        if (sesion.isEmpty()) return;

        String nombre = valor(ctx, "nombre");
        String correo = valor(ctx, "correo");
        String password = ctx.formParam("password") == null ? "" : ctx.formParam("password");

        try {
            Usuario creado = participanteService.registrar(new NuevoParticipante(nombre, correo, password));
            flashOk(ctx, "Participante " + creado.getNombre() + " registrado. Ya puede iniciar sesión con " + creado.getCorreo() + ".");
            ctx.redirect("/participantes");
        } catch (ReglaNegocioException e) {
            ctx.status(400);
            Map<String, Object> model = modeloBase(ctx, sesion.get(), "Participantes");
            model.put("flashError", e.getMessage());
            model.put("participantes", participanteService.listarParticipantes());
            model.put("nombre", nombre);
            model.put("correo", correo);
            ctx.render("talleres/participantes.jte", model);
        }
    }

    private static String valor(Context ctx, String campo) {
        String v = ctx.formParam(campo);
        return v == null ? "" : v.trim();
    }
}
