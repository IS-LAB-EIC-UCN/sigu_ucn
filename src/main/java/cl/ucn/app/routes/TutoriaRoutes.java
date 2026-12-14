package cl.ucn.app.routes;

import cl.ucn.app.config.JpaTransaccion;
import cl.ucn.app.controller.AgendaController;
import cl.ucn.app.controller.GestionTutoriaController;
import cl.ucn.app.controller.TutoriaController;
import cl.ucn.app.repository.AsignaturaRepositoryImpl;
import cl.ucn.app.repository.TutorRepositoryImpl;
import cl.ucn.app.repository.EstudianteRepositoryImpl;
import cl.ucn.app.repository.InscripcionTutoriaRepositoryImpl;
import cl.ucn.app.repository.TutoriaRepositoryImpl;
import cl.ucn.app.service.AgendaService;
import cl.ucn.app.service.AsignaturaService;
import cl.ucn.app.service.TutorService;
import cl.ucn.app.service.GestionTutoriaService;
import cl.ucn.app.service.ReservaTutoriaService;
import cl.ucn.app.service.TutoriaBusquedaService;
import cl.ucn.app.service.TutoriaService;
import cl.ucn.app.util.AuthMiddleware;
import io.javalin.config.JavalinConfig;
import io.javalin.http.HandlerType;

import java.time.Clock;

public final class TutoriaRoutes {

    private TutoriaRoutes() {
    }

    public static void register(JavalinConfig config) {
        TutoriaRepositoryImpl tutorias = new TutoriaRepositoryImpl();
        TutorRepositoryImpl tutores = new TutorRepositoryImpl();
        EstudianteRepositoryImpl estudiantes = new EstudianteRepositoryImpl();
        InscripcionTutoriaRepositoryImpl inscripciones = new InscripcionTutoriaRepositoryImpl();
        JpaTransaccion transaccion = new JpaTransaccion();
        Clock reloj = Clock.systemDefaultZone();

        AsignaturaRepositoryImpl asignaturas = new AsignaturaRepositoryImpl();
        TutoriaController controller = new TutoriaController(
                new TutoriaService(tutorias, tutores, transaccion, reloj),
                new ReservaTutoriaService(tutorias, inscripciones, estudiantes, transaccion, reloj),
                new AsignaturaService(asignaturas, tutorias),
                new TutorService(tutores, estudiantes, asignaturas),
                new TutoriaBusquedaService(tutorias, inscripciones, reloj),
                reloj);
        GestionTutoriaController gestion = new GestionTutoriaController(
                new GestionTutoriaService(tutorias, inscripciones, transaccion, reloj));
        AgendaController agendaController = new AgendaController(
                new AgendaService(estudiantes, inscripciones, tutorias), reloj);

        config.routes.before("/tutorias", AuthMiddleware::requireLogin);
        config.routes.before("/tutorias/*", AuthMiddleware::requireLogin);
        config.routes.before("/tutorias", ctx -> {
            controller.actualizarPerfil(ctx);
            if (ctx.method() == HandlerType.POST) {
                AuthMiddleware.requireTutor(ctx);
            }
        });
        config.routes.before("/tutorias/*", controller::actualizarPerfil);
        config.routes.before("/tutorias/publicar", AuthMiddleware::requireTutor);
        config.routes.before("/tutorias/{id}/asistencia", AuthMiddleware::requireTutor);
        config.routes.before("/tutorias/{id}/cancelar", AuthMiddleware::requireTutor);
        config.routes.before("/tutorias/{id}/reservar", AuthMiddleware::requireLogin);
        config.routes.before("/tutorias/inscripciones/*", AuthMiddleware::requireLogin);

        config.routes.get("/tutorias", controller::listar);
        config.routes.get("/tutorias/agenda", agendaController::mostrar);
        config.routes.get("/tutorias/historial", agendaController::historial);
        config.routes.get("/tutorias/{id}/asistencia", gestion::mostrarAsistencia);
        config.routes.post("/tutorias/{id}/asistencia", gestion::registrarAsistencia);
        config.routes.post("/tutorias/{id}/cancelar", gestion::cancelar);
        config.routes.get("/tutorias/publicar", controller::mostrarPublicar);
        config.routes.post("/tutorias", controller::publicar);
        config.routes.get("/tutorias/{id}", controller::detalle);
        config.routes.post("/tutorias/{id}/reservar", controller::reservar);
        config.routes.post("/tutorias/inscripciones/{inscripcionId}/cancelar", controller::cancelarReserva);
    }
}
