package cl.ucn.app.controller;

import cl.ucn.app.model.Usuario;
import cl.ucn.app.service.AuthService;
import cl.ucn.app.service.TutorService;
import cl.ucn.app.util.SessionUtil;
import io.javalin.http.Context;

import java.util.HashMap;
import java.util.Map;

public class AuthController {

    private final AuthService authService;
    private final TutorService tutorService;

    public AuthController(AuthService authService, TutorService tutorService) {
        this.authService = authService;
        this.tutorService = tutorService;
    }

    public void showLogin(Context ctx) {
        String mensaje = ctx.consumeSessionAttribute("registroMensaje");
        Map<String, Object> model = new HashMap<>();
        model.put("error", "");
        model.put("mensaje", mensaje);
        ctx.render("login.jte", model);
    }

    public void doLogin(Context ctx) {
        ctx.req().getSession().invalidate();
        String correo = ctx.formParam("correo");
        String password = ctx.formParam("password");

        if (correo == null || correo.isBlank() || password == null || password.isBlank()) {
            ctx.status(400);
            ctx.render("login.jte", Map.of("error", "Ingresa tu correo y contraseña."));
            return;
        }

        Usuario usuario = authService.autenticar(correo, password);

        if (usuario == null) {
            ctx.status(401);
            ctx.render("login.jte", Map.of("error", "Credenciales inválidas o usuario inactivo."));
            return;
        }

        ctx.sessionAttribute(SessionUtil.USUARIO_ID, usuario.getId());
        ctx.sessionAttribute(SessionUtil.USUARIO_NOMBRE, usuario.getNombre());
        ctx.sessionAttribute(SessionUtil.USUARIO_CORREO, usuario.getCorreo());
        ctx.sessionAttribute(SessionUtil.USUARIO_ROL, usuario.getRol().getNombre());
        SessionUtil.actualizarTutor(ctx, tutorService.idCertificado(usuario.getId()));

        ctx.redirect("/home");
    }

    public void logout(Context ctx) {
        ctx.req().getSession().invalidate();
        ctx.redirect("/login");
    }
}
