package cl.ucn.app.util;

import cl.ucn.app.exception.ForbiddenException;
import io.javalin.http.Context;

public final class AuthMiddleware {

    private AuthMiddleware() {
    }

    public static void requireLogin(Context ctx) {
        if (SessionUtil.usuarioId(ctx) == null) {
            ctx.redirect("/login");
            ctx.skipRemainingHandlers();
        }
    }

    public static void requireAdmin(Context ctx) {
        if (SessionUtil.usuarioId(ctx) == null) {
            ctx.redirect("/login");
            ctx.skipRemainingHandlers();
            return;
        }
        if (!SessionUtil.esAdmin(ctx)) {
            throw new ForbiddenException("Solo el administrador puede acceder a esta sección.");
        }
    }

    public static void requireTutor(Context ctx) {
        if (SessionUtil.usuarioId(ctx) == null) {
            ctx.redirect("/login");
            ctx.skipRemainingHandlers();
            return;
        }
        if (!SessionUtil.esTutor(ctx)) {
            throw new ForbiddenException("Solo los tutores habilitados pueden acceder a esta sección.");
        }
    }
}
