package cl.ucn.app.routes;

import cl.ucn.app.controller.AuthController;
import cl.ucn.app.repository.JpaUsuarioRepository;
import cl.ucn.app.security.Pbkdf2PasswordHasher;
import cl.ucn.app.service.AuthService;
import io.javalin.config.JavalinConfig;

public final class AuthRoutes {
    private AuthRoutes() {}

    public static void register(JavalinConfig config) {
        AuthController authController = new AuthController(
                new AuthService(new JpaUsuarioRepository(), new Pbkdf2PasswordHasher()));

        // Usamos la propiedad .routes del objeto config
        config.routes.get("/login", authController::showLogin);
        config.routes.post("/login", authController::doLogin);
        config.routes.get("/logout", authController::logout);
    }
}