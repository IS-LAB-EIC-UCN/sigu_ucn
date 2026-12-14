package cl.ucn.app.controller;

import cl.ucn.app.dto.TutoriaDetalle;
import cl.ucn.app.dto.TutoriaFiltro;
import cl.ucn.app.dto.TutoriaForm;
import cl.ucn.app.exception.ForbiddenException;
import cl.ucn.app.exception.ValidationException;
import cl.ucn.app.model.Tutoria;
import cl.ucn.app.service.AsignaturaService;
import cl.ucn.app.service.TutorService;
import cl.ucn.app.service.ReservaTutoriaService;
import cl.ucn.app.service.TutoriaService;
import cl.ucn.app.service.TutoriaBusquedaService;
import cl.ucn.app.service.TutoriaValidacionException;
import cl.ucn.app.util.SessionUtil;
import cl.ucn.app.util.VistaUtil;
import io.javalin.http.Context;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

public class TutoriaController {

    private static final String RUTA_LISTADO = "/tutorias";
    private static final String MENSAJE = "tutoriasMensaje";
    private static final String ERROR = "tutoriasError";

    private final TutoriaService tutoriaService;
    private final TutoriaBusquedaService busquedaService;
    private final ReservaTutoriaService reservaService;
    private final AsignaturaService asignaturaService;
    private final TutorService tutorService;
    private final Clock reloj;

    public TutoriaController(TutoriaService tutoriaService, ReservaTutoriaService reservaService,
                             AsignaturaService asignaturaService, TutorService tutorService,
                             TutoriaBusquedaService busquedaService, Clock reloj) {
        this.reloj = reloj;
        this.busquedaService = busquedaService;
        this.tutoriaService = tutoriaService;
        this.reservaService = reservaService;
        this.asignaturaService = asignaturaService;
        this.tutorService = tutorService;
    }

    public void actualizarPerfil(Context ctx) {
        SessionUtil.actualizarTutor(ctx, tutorService.idCertificado(SessionUtil.usuarioId(ctx)));
    }

    public void listar(Context ctx) {
        String mensaje = ctx.consumeSessionAttribute(MENSAJE);
        String error = ctx.consumeSessionAttribute(ERROR);
        TutoriaFiltro filtro;
        try {
            filtro = TutoriaFiltro.desde(
                    ctx.queryParam("asignaturaId"), ctx.queryParam("tutorId"), ctx.queryParam("fecha"));
        } catch (ValidationException e) {
            // Un filtro mal escrito no debe ocultar el listado: se muestra sin filtros y con el aviso.
            filtro = TutoriaFiltro.vacio();
            error = error != null ? error : e.getMessage();
        }

        Map<String, Object> model = crearModelo(ctx, "Tutorías disponibles - SIGU-UCN");
        model.put("tutorias", busquedaService.buscar(filtro));
        model.put("filtro", filtro);
        model.put("asignaturas", asignaturaService.listar());
        model.put("tutores", tutorService.listar());
        model.put("mensaje", mensaje);
        model.put("error", error);
        ctx.render("tutorias/listado.jte", model);
    }

    public void detalle(Context ctx) {
        Long usuarioId = SessionUtil.usuarioId(ctx);
        Long id = leerId(ctx, "id");
        // Los avisos se leen antes de buscar, para que no queden pendientes si la tutoría no existe.
        String mensaje = ctx.consumeSessionAttribute(MENSAJE);
        String error = ctx.consumeSessionAttribute(ERROR);

        TutoriaDetalle tutoria = busquedaService.buscarDetalle(id);

        Map<String, Object> model = crearModelo(ctx, "Detalle de tutoría - SIGU-UCN");
        model.put("tutoria", tutoria);
        model.put("ahora", LocalDateTime.now(reloj));
        model.put("esPropia", tutoria.tutoria().getTutor().getId().equals(SessionUtil.tutorId(ctx)));
        model.put("yaReservada", reservaService.tieneReservaActiva(usuarioId, id));
        model.put("mensaje", mensaje);
        model.put("error", error);
        ctx.render("tutorias/detalle.jte", model);
    }

    public void mostrarPublicar(Context ctx) {
        Long usuarioId = SessionUtil.usuarioId(ctx);
        mostrarFormularioPublicar(ctx, usuarioId, TutoriaForm.vacio(), Map.of());
    }

    public void publicar(Context ctx) {
        Long usuarioId = SessionUtil.usuarioId(ctx);
        TutoriaForm form = new TutoriaForm(
                ctx.formParam("asignaturaId"),
                ctx.formParam("fecha"),
                ctx.formParam("horaInicio"),
                ctx.formParam("horaFin"),
                ctx.formParam("modalidad"),
                ctx.formParam("sala"),
                ctx.formParam("capacidad")
        );

        try {
            Tutoria tutoria = tutoriaService.publicar(usuarioId, form);
            ctx.sessionAttribute(MENSAJE, "Tutoría publicada: " + tutoria.getInicio().toLocalDate()
                    + " a las " + tutoria.getInicio().toLocalTime() + ".");
            ctx.redirect(RUTA_LISTADO);
        } catch (TutoriaValidacionException e) {
            if (e.getErrores().isEmpty()) {
                throw new ForbiddenException(e.getMessage());
            }
            ctx.status(400);
            mostrarFormularioPublicar(ctx, usuarioId, form, e.getErrores());
        }
    }

    public void reservar(Context ctx) {
        Long usuarioId = SessionUtil.usuarioId(ctx);
        Long id = leerId(ctx, "id");

        try {
            reservaService.reservar(usuarioId, id);
            ctx.sessionAttribute(MENSAJE, "Reserva confirmada. Ya puedes verla en tu agenda.");
        } catch (TutoriaValidacionException e) {
            ctx.sessionAttribute(ERROR, e.getMessage());
        }
        ctx.redirect(id == null ? RUTA_LISTADO : RUTA_LISTADO + "/" + id);
    }

    public void cancelarReserva(Context ctx) {
        Long usuarioId = SessionUtil.usuarioId(ctx);
        Long inscripcionId = leerId(ctx, "inscripcionId");

        try {
            reservaService.cancelar(usuarioId, inscripcionId, ctx.formParam("motivo"));
            ctx.sessionAttribute(MENSAJE, "Reserva cancelada. El cupo volvió a estar disponible.");
        } catch (TutoriaValidacionException e) {
            ctx.sessionAttribute(ERROR, e.getMessage());
        }
        ctx.redirect("/tutorias/agenda");
    }

    private void mostrarFormularioPublicar(Context ctx, Long usuarioId, TutoriaForm form,
                                           Map<String, String> errores) {
        Map<String, Object> model = crearModelo(ctx, "Publicar tutoría - SIGU-UCN");
        model.put("form", form);
        model.put("asignaturas", tutoriaService.asignaturasCertificadas(usuarioId));
        model.put("errores", errores);
        ctx.render("tutorias/publicar.jte", model);
    }

    private Long leerId(Context ctx, String parametro) {
        try {
            return Long.parseLong(ctx.pathParam(parametro));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Map<String, Object> crearModelo(Context ctx, String titulo) {
        Map<String, Object> model = new HashMap<>(VistaUtil.modeloBase(ctx, titulo));
        model.put("tienePerfil", SessionUtil.esTutor(ctx) || ("ESTUDIANTE".equals(SessionUtil.usuarioRol(ctx))
                && reservaService.tienePerfil(SessionUtil.usuarioId(ctx))));
        return model;
    }
}
