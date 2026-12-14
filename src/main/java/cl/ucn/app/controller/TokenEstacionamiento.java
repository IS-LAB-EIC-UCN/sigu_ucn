package cl.ucn.app.controller;

import java.util.UUID;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

final class TokenEstacionamiento {
    private static final String ATRIBUTO = "tokenEstacionamiento";

    private TokenEstacionamiento() {
    }

    static String obtener(Context ctx) {
        String token = ctx.sessionAttribute(ATRIBUTO);
        if (token == null) {
            token = UUID.randomUUID().toString();
            ctx.sessionAttribute(ATRIBUTO, token);
        }
        return token;
    }

    static boolean validar(Context ctx) {
        String token = ctx.sessionAttribute(ATRIBUTO);
        if (token != null && token.equals(ctx.formParam("token"))) {
            return true;
        }

        ctx.status(HttpStatus.FORBIDDEN).result("Formulario inválido. Vuelve a abrir la página.");
        return false;
    }
}
