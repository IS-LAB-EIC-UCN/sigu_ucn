package cl.ucn.app.routes;

import cl.ucn.app.controller.AuthController;
import cl.ucn.app.controller.RegistroController;
import cl.ucn.app.repository.AsignaturaRepositoryImpl;
import cl.ucn.app.repository.EstudianteRepositoryImpl;
import cl.ucn.app.repository.RegistroRepositoryImpl;
import cl.ucn.app.repository.TutorRepositoryImpl;
import cl.ucn.app.repository.UsuarioRepository;
import cl.ucn.app.service.AuthService;
import cl.ucn.app.service.RegistroService;
import cl.ucn.app.service.TutorService;
import cl.ucn.app.util.AuthMiddleware;
import io.javalin.config.JavalinConfig;

public final class AuthRoutes {

    private AuthRoutes() {
    }

    public static void register(JavalinConfig config) {
        EstudianteRepositoryImpl estudiantes = new EstudianteRepositoryImpl();
        TutorService tutorService = new TutorService(new TutorRepositoryImpl(), estudiantes, new AsignaturaRepositoryImpl());
        AuthController authController = new AuthController(new AuthService(new UsuarioRepository()), tutorService);
        RegistroController registroController = new RegistroController(
                new RegistroService(new RegistroRepositoryImpl(estudiantes)));

        config.routes.get("/login", authController::showLogin);
        config.routes.post("/login", authController::doLogin);
        config.routes.get("/logout", authController::logout);
        config.routes.get("/registro", registroController::mostrar);
        config.routes.post("/registro", registroController::registrar);
        config.routes.before("/tutorias/admin/estudiantes/activacion", AuthMiddleware::requireAdmin);
        config.routes.post("/tutorias/admin/estudiantes/activacion", registroController::emitirCodigo);
    }
}
