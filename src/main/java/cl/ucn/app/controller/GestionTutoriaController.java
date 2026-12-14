package cl.ucn.app.controller;

import cl.ucn.app.dto.NominaTutoria;
import cl.ucn.app.service.GestionTutoriaService;
import cl.ucn.app.service.TutoriaValidacionException;
import cl.ucn.app.util.SessionUtil;
import cl.ucn.app.util.VistaUtil;
import io.javalin.http.Context;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GestionTutoriaController {

    private final GestionTutoriaService servicio;

    public GestionTutoriaController(GestionTutoriaService servicio) {
        this.servicio = servicio;
    }

    public void cancelar(Context ctx) {
        try {
            servicio.cancelar(SessionUtil.tutorId(ctx), idTutoria(ctx), ctx.formParam("motivo"));
            ctx.sessionAttribute("tutoriasMensaje", "Tutoría cancelada. El motivo está disponible en el historial.");
        } catch (TutoriaValidacionException e) {
            ctx.sessionAttribute("tutoriasError", e.getMessage());
        }
        ctx.redirect("/tutorias/agenda");
    }

    public void mostrarAsistencia(Context ctx) {
        Long id = idTutoria(ctx);
        // El aviso se lee antes de consultar, para que no quede pendiente si la consulta falla.
        String error = ctx.consumeSessionAttribute("tutoriasError");
        NominaTutoria nomina;
        try {
            nomina = servicio.consultarAsistencia(SessionUtil.tutorId(ctx), id);
        } catch (TutoriaValidacionException e) {
            // Tutoría en curso, cancelada o ya realizada: se informa en la agenda.
            ctx.sessionAttribute("tutoriasError", e.getMessage());
            ctx.redirect("/tutorias/agenda");
            return;
        }
        Map<String, Object> modelo = VistaUtil.modeloBase(ctx, "Asistencia - SIGU-UCN");
        modelo.put("nomina", nomina);
        modelo.put("tutoriaId", id);
        modelo.put("error", error);
        ctx.render("tutorias/asistencia.jte", modelo);
    }

    public void registrarAsistencia(Context ctx) {
        Long id = idTutoria(ctx);
        try {
            servicio.registrarAsistencia(SessionUtil.tutorId(ctx), id, leerAsistencia(ctx.formParamMap()));
            ctx.sessionAttribute("tutoriasMensaje", "Asistencia registrada. La tutoría quedó realizada.");
            ctx.redirect("/tutorias/historial");
        } catch (TutoriaValidacionException e) {
            ctx.sessionAttribute("tutoriasError", e.getMessage());
            // Sin campo es un error de estado (por ejemplo, la asistencia ya se registró en otra
            // pestaña): volver a la nómina no tiene sentido, así que se informa en la agenda.
            ctx.redirect(e.getCampo() == null ? "/tutorias/agenda" : "/tutorias/" + id + "/asistencia");
        }
    }

    private Map<Long, Boolean> leerAsistencia(Map<String, List<String>> campos) {
        Map<Long, Boolean> marcas = new HashMap<>();
        for (var campo : campos.entrySet()) {
            String nombre = campo.getKey();
            List<String> valores = campo.getValue();
            if (!nombre.matches("asistencia_[1-9][0-9]*") || valores.size() != 1
                    || !List.of("presente", "ausente").contains(valores.getFirst())) {
                throw new TutoriaValidacionException("asistencia", "Revisa los datos de asistencia.");
            }
            try {
                Long id = Long.valueOf(nombre.substring("asistencia_".length()));
                marcas.put(id, "presente".equals(valores.getFirst()));
            } catch (NumberFormatException e) {
                throw new TutoriaValidacionException("asistencia", "La inscripción no es válida.");
            }
        }
        return marcas;
    }

    private Long idTutoria(Context ctx) {
        try {
            return Long.valueOf(ctx.pathParam("id"));
        } catch (NumberFormatException e) {
            throw new TutoriaValidacionException("id", "El identificador de la tutoría no es válido.");
        }
    }
}
