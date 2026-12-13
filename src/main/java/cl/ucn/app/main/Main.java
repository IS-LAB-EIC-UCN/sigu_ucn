package cl.ucn.app.main;

import cl.ucn.app.config.ErrorHandlers;
import cl.ucn.app.routes.AuthRoutes;
import cl.ucn.app.routes.HomeRoutes;
import cl.ucn.app.routes.TutoriaAdminRoutes;
import cl.ucn.app.routes.TutoriaRoutes;
import io.javalin.Javalin;
import io.javalin.rendering.template.JavalinJte;
import gg.jte.ContentType;
import gg.jte.TemplateEngine;
import gg.jte.resolve.ResourceCodeResolver;

import java.nio.file.Paths;

public class Main {

    public static void main(String[] args) {
        Javalin app = Javalin.create(config -> {
            TemplateEngine engine = TemplateEngine.create(
                    new ResourceCodeResolver("jte"),
                    Paths.get("jte-classes"),
                    ContentType.Html,
                    Main.class.getClassLoader()
            );
            config.fileRenderer(new JavalinJte(engine));
            config.staticFiles.add("/static");

            AuthRoutes.register(config);
            HomeRoutes.register(config);
            TutoriaAdminRoutes.register(config);
            TutoriaRoutes.register(config);
            ErrorHandlers.register(config);
        });

        app.start(Integer.parseInt(System.getenv().getOrDefault("PORT", "7000")));
    }
}
