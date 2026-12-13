package cl.ucn.app.config;

import cl.ucn.app.exception.BusinessException;
import cl.ucn.app.exception.ForbiddenException;
import cl.ucn.app.exception.NotFoundException;
import cl.ucn.app.exception.ValidationException;
import cl.ucn.app.util.VistaUtil;
import io.javalin.config.JavalinConfig;
import io.javalin.http.Context;
import io.javalin.http.HttpResponseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * Manejo centralizado de errores HTTP del sistema.
 *
 * <p>Traduce las excepciones de negocio a respuestas 400/403/404 con la vista
 * {@code tutorias/error.jte} y deja los fallos inesperados en un 500 genérico: el detalle
 * técnico y la traza solo van al log, nunca a la respuesta.</p>
 */
public final class ErrorHandlers {

    private static final Logger LOG = LoggerFactory.getLogger(ErrorHandlers.class);

    static final String VISTA_ERROR = "tutorias/error.jte";
    private static final String TITULO = "Error - SIGU-UCN";

    private static final String ENCABEZADO_400 = "Revisa los datos ingresados";
    private static final String ENCABEZADO_403 = "Acceso restringido";
    private static final String ENCABEZADO_404 = "Página no encontrada";
    private static final String ENCABEZADO_500 = "Error inesperado";

    private static final String MENSAJE_404 = "La página que buscas no existe o fue movida.";
    static final String MENSAJE_500 = "Ocurrió un error inesperado. Intenta nuevamente en unos minutos.";

    private ErrorHandlers() {
    }

    public static void register(JavalinConfig config) {
        config.routes.exception(ValidationException.class, ErrorHandlers::manejarValidacion);
        config.routes.exception(NotFoundException.class, ErrorHandlers::manejarNoEncontrado);
        config.routes.exception(ForbiddenException.class, ErrorHandlers::manejarProhibido);
        config.routes.exception(BusinessException.class, ErrorHandlers::manejarNegocio);

        // Errores HTTP que lanza el propio Javalin (ruta inexistente, método no permitido, etc.).
        config.routes.exception(HttpResponseException.class, ErrorHandlers::manejarHttp);

        config.routes.exception(Exception.class, ErrorHandlers::manejarInesperado);

        config.routes.error(404, "text/html", ctx -> renderizar(ctx, 404, ENCABEZADO_404, MENSAJE_404));
        config.routes.error(500, "text/html", ctx -> renderizar(ctx, 500, ENCABEZADO_500, MENSAJE_500));
    }

    static void manejarValidacion(ValidationException e, Context ctx) {
        responder(ctx, 400, ENCABEZADO_400, e.getMessage(), e);
    }

    static void manejarNoEncontrado(NotFoundException e, Context ctx) {
        responder(ctx, 404, ENCABEZADO_404, e.getMessage(), e);
    }

    static void manejarProhibido(ForbiddenException e, Context ctx) {
        responder(ctx, 403, ENCABEZADO_403, e.getMessage(), e);
    }

    static void manejarNegocio(BusinessException e, Context ctx) {
        responder(ctx, 400, ENCABEZADO_400, e.getMessage(), e);
    }

    static void manejarHttp(HttpResponseException e, Context ctx) {
        int estado = e.getStatus();
        if (estado >= 500) {
            responder(ctx, 500, ENCABEZADO_500, MENSAJE_500, e);
            return;
        }
        responder(ctx, estado, encabezadoPara(estado), e.getMessage(), e);
    }

    static void manejarInesperado(Exception e, Context ctx) {
        responder(ctx, 500, ENCABEZADO_500, MENSAJE_500, e);
    }

    static void manejarError404(Context ctx) {
        renderizar(ctx, 404, ENCABEZADO_404, MENSAJE_404);
    }

    static void manejarError500(Context ctx) {
        renderizar(ctx, 500, ENCABEZADO_500, MENSAJE_500);
    }

    private static void responder(Context ctx, int estado, String encabezado, String mensaje, Exception causa) {
        if (estado >= 500) {
            LOG.error("Error {} en {} {}", estado, ctx.method(), ctx.path(), causa);
            renderizar(ctx, estado, encabezado, MENSAJE_500);
            return;
        }
        LOG.warn("Error {} en {} {}: {}", estado, ctx.method(), ctx.path(), mensaje);
        renderizar(ctx, estado, encabezado, mensaje);
    }

    private static String encabezadoPara(int estado) {
        return switch (estado) {
            case 400 -> ENCABEZADO_400;
            case 401, 403 -> ENCABEZADO_403;
            case 404 -> ENCABEZADO_404;
            default -> estado >= 500 ? ENCABEZADO_500 : "No es posible completar la operación";
        };
    }

    private static void renderizar(Context ctx, int estado, String encabezado, String mensaje) {
        try {
            if (ctx.res().isCommitted()) {
                return;
            }
            Map<String, Object> model = VistaUtil.modeloBase(ctx, TITULO);
            model.put("encabezado", encabezado);
            model.put("mensaje", mensaje);
            ctx.status(estado).render(VISTA_ERROR, model);
        } catch (RuntimeException errorDeRender) {
            LOG.error("No fue posible renderizar la vista de error {}", VISTA_ERROR, errorDeRender);
            ctx.status(estado).result(mensaje == null ? "" : mensaje);
        }
    }
}
