package cl.ucn.app.routes;

import cl.ucn.app.controller.talleres.InscripcionController;
import cl.ucn.app.controller.talleres.ParticipanteController;
import cl.ucn.app.controller.talleres.TallerController;
import cl.ucn.app.service.talleres.TalleresModule;
import io.javalin.config.JavalinConfig;

/** Rutas del módulo Grupo 3 - Inscripción a talleres. */
public final class TallerRoutes {

    private TallerRoutes() {
    }

    public static void register(JavalinConfig config) {
        TalleresModule modulo = new TalleresModule();
        TallerController tallerController = new TallerController(modulo.tallerService(), modulo.inscripcionService());
        InscripcionController inscripcionController = new InscripcionController(modulo.inscripcionService());
        ParticipanteController participanteController = new ParticipanteController(modulo.participanteService());

        // Las rutas fijas van antes que /talleres/{id}
        config.routes.get("/talleres", tallerController::listar);
        config.routes.get("/talleres/nuevo", tallerController::formularioNuevo);
        config.routes.get("/talleres/propuestas", tallerController::listarPropuestas);
        config.routes.post("/talleres", tallerController::registrar);

        config.routes.get("/talleres/{id}", tallerController::detalle);
        config.routes.get("/talleres/{id}/editar", tallerController::formularioEditar);
        config.routes.post("/talleres/{id}/editar", tallerController::editar);
        config.routes.post("/talleres/{id}/cancelar", tallerController::cancelar);
        config.routes.get("/talleres/{id}/revisar", tallerController::formularioRevisar);
        config.routes.post("/talleres/{id}/aprobar", tallerController::aprobarPropuesta);
        config.routes.post("/talleres/{id}/rechazar", tallerController::rechazarPropuesta);
        config.routes.post("/talleres/{id}/inscribir", inscripcionController::inscribir);

        config.routes.get("/mis-inscripciones", inscripcionController::misInscripciones);
        config.routes.post("/inscripciones/{id}/anular", inscripcionController::anular);

        // Vistas del docente: talleres asignados y propuestas voluntarias
        config.routes.get("/docente/talleres", tallerController::misTalleresDocente);
        config.routes.get("/docente/proponer", tallerController::formularioProponer);
        config.routes.post("/docente/proponer", tallerController::proponer);

        // RF1: registro de participantes (solo admin)
        config.routes.get("/participantes", participanteController::listar);
        config.routes.post("/participantes", participanteController::registrar);
    }
}
