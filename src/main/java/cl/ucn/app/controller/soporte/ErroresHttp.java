package cl.ucn.app.controller.soporte;

import io.javalin.http.BadRequestResponse;
import io.javalin.http.Context;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Function;
import java.util.function.Predicate;

final class ErroresHttp {
    private static final Logger LOG = LoggerFactory.getLogger(ErroresHttp.class);

    private record Regla(Predicate<Exception> aplica, int estado, Function<Exception, String> mensaje) {}

    private static final List<Regla> REGLAS = List.of(
            new Regla(e -> e instanceof SecurityException, 403, Exception::getMessage),
            new Regla(e -> e instanceof NoSuchElementException, 404, Exception::getMessage),
            new Regla(e -> e instanceof IllegalStateException, 409, Exception::getMessage),
            new Regla(e -> e instanceof IllegalArgumentException || e instanceof BadRequestResponse, 400,
                    e -> "Los datos enviados no son válidos: " + e.getMessage()),
            new Regla(e -> estadoSql(e).startsWith("22"), 400,
                    e -> "Los datos enviados no son válidos: contienen caracteres no permitidos."),
            new Regla(e -> "23505".equals(estadoSql(e)), 409, e -> "Ya existe un registro con esos datos.")
    );

    private ErroresHttp() {}

    static void responder(Context ctx, Exception error) {
        for (Regla regla : REGLAS) {
            if (regla.aplica().test(error)) {
                SoporteHttp.responderError(ctx, regla.estado(), regla.mensaje().apply(error));
                return;
            }
        }
        LOG.error("Error en módulo de soporte", error);
        SoporteHttp.responderError(ctx, 500, "Ocurrió un error interno.");
    }

    private static String estadoSql(Throwable error) {
        for (Throwable causa = error; causa != null; causa = causa.getCause()) {
            if (causa instanceof SQLException sql && sql.getSQLState() != null) {
                return sql.getSQLState();
            }
            if (causa.getCause() == causa) {
                break;
            }
        }
        return "";
    }
}
