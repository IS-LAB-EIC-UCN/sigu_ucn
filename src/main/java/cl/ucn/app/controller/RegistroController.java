package cl.ucn.app.controller;

import cl.ucn.app.dto.RegistroForm;
import cl.ucn.app.service.RegistroService;
import cl.ucn.app.service.TutoriaValidacionException;
import io.javalin.http.Context;

import java.util.HashMap;
import java.util.Map;

public class RegistroController {

    private final RegistroService registroService;

    public RegistroController(RegistroService registroService) {
        this.registroService = registroService;
    }

    public void mostrar(Context ctx) {
        ctx.render("registro.jte", modelo(null, formularioVacio()));
    }

    public void emitirCodigo(Context ctx) {
        try {
            String correo = ctx.formParam("correo");
            String codigo = registroService.emitirCodigo(correo);
            ctx.sessionAttribute("tutoriasMensaje", "Código para " + correo + " (válido por 15 minutos): " + codigo);
        } catch (TutoriaValidacionException e) {
            ctx.sessionAttribute("tutoriasError", e.getMessage());
        }
        ctx.redirect("/tutorias/admin/estudiantes");
    }

    public void registrar(Context ctx) {
        RegistroForm form = new RegistroForm(
                ctx.formParam("nombre"),
                ctx.formParam("correo"),
                ctx.formParam("carrera"),
                ctx.formParam("semestre"),
                ctx.formParam("password"),
                ctx.formParam("confirmacion")
        );
        try {
            registroService.registrar(form, ctx.formParam("codigo"));
            ctx.sessionAttribute("registroMensaje", "Cuenta creada. Si faltan asignaturas, solicita al administrador que las asocie.");
            ctx.redirect("/login");
        } catch (TutoriaValidacionException e) {
            ctx.status(400);
            Map<String, Object> model = modelo(e, form);
            // El código no forma parte de RegistroForm; se conserva para no tener que pedirlo de nuevo.
            String codigo = ctx.formParam("codigo");
            model.put("codigo", codigo == null ? "" : codigo);
            ctx.render("registro.jte", model);
        }
    }

    private Map<String, Object> modelo(TutoriaValidacionException error, RegistroForm form) {
        Map<String, Object> model = new HashMap<>();
        model.put("form", form);
        model.put("error", error == null ? null : error.getMessage());
        model.put("campoError", error == null ? null : error.getCampo());
        return model;
    }

    private RegistroForm formularioVacio() {
        return new RegistroForm("", "", "", "", "", "");
    }
}
