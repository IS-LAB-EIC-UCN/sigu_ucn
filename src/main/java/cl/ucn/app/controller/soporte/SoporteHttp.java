package cl.ucn.app.controller.soporte;

import cl.ucn.app.model.soporte.Ticket;
import io.javalin.http.Context;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

final class SoporteHttp {
    private SoporteHttp() {}

    static Long usuarioId(Context ctx) {
        return ctx.sessionAttribute("usuarioId");
    }

    static boolean validarSesion(Context ctx) {
        if (ctx.sessionAttribute("usuarioId") != null) {
            return true;
        }
        responderError(ctx, 401, "Debe iniciar sesión.");
        return false;
    }

    static boolean validarCsrf(Context ctx, String recibido) {
        String esperado = ctx.sessionAttribute("soporteCsrf");
        if (esperado != null && esperado.equals(recibido)) {
            return true;
        }
        responderError(ctx, 403, "Solicitud no autorizada.");
        return false;
    }

    static boolean validarEscritura(Context ctx) {
        return validarSesion(ctx) && validarCsrf(ctx, ctx.header("X-CSRF-Token"));
    }

    static void ejecutar(Context ctx, Runnable operacion) {
        try {
            operacion.run();
        } catch (Exception e) {
            ErroresHttp.responder(ctx, e);
        }
    }

    static Long leerId(Context ctx) {
        try {
            return Long.parseLong(ctx.pathParam("id"));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Id de ticket no válido.");
        }
    }

    static <T> T leerCuerpo(Context ctx, Class<T> tipo) {
        try {
            return Objects.requireNonNull(ctx.bodyAsClass(tipo));
        } catch (Exception e) {
            throw new IllegalArgumentException("El cuerpo JSON no es válido.");
        }
    }

    static <E extends Enum<E>> E leerEnum(String valor, Class<E> tipo) {
        if (valor == null || valor.isBlank()) return null;
        try {
            return Enum.valueOf(tipo, valor.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Filtro " + tipo.getSimpleName() + " no válido.");
        }
    }

    static Long leerLongOpcional(String valor, String campo) {
        if (valor == null || valor.isBlank()) return null;
        try {
            return Long.parseLong(valor);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(campo + " no válido.");
        }
    }

    static void responderOk(Context ctx, String mensaje, Object datos) {
        ctx.status(200).json(Map.of("exito", true, "mensaje", mensaje, "datos", datos));
    }

    static void responderCreado(Context ctx, String mensaje, Object datos) {
        ctx.status(201).json(Map.of("exito", true, "mensaje", mensaje, "datos", datos));
    }

    static void responderError(Context ctx, int estado, String mensaje) {
        ctx.status(estado).json(Map.of("exito", false, "mensaje", mensaje, "datos", Map.of()));
    }

    static List<Map<String, Object>> resumen(List<Ticket> tickets) {
        return tickets.stream()
                .map(ticket -> Map.<String, Object>of(
                        "id", ticket.getId(),
                        "titulo", ticket.getTitulo(),
                        "estado", ticket.getEstado().name(),
                        "categoria", ticket.getCategoria() == null ? "Sin clasificar" : ticket.getCategoria().getNombre(),
                        "prioridad", ticket.getPrioridad() == null ? "Sin definir" : ticket.getPrioridad().name()
                )).toList();
    }
}
