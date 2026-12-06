package cl.ucn.app.controller;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import cl.ucn.app.service.IngresoEstacionamientoService;
import cl.ucn.app.service.IngresoEstacionamientoService.AccesoDenegadoException;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

public class IngresoEstacionamientoController {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(IngresoEstacionamientoController.class);
    private static final String RUTA = "/estacionamientos/ingreso";
    private static final String AVISO = "avisoIngreso";
    private static final String TOKEN = "tokenIngreso";

    private static final DateTimeFormatter FORMATO =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final IngresoEstacionamientoService service;

    public IngresoEstacionamientoController() {
        this(new IngresoEstacionamientoService());
    }

    public IngresoEstacionamientoController(
            IngresoEstacionamientoService service) {
        this.service = Objects.requireNonNull(service);
    }

    public void mostrarFormulario(Context ctx) {
        Long usuarioId = ctx.sessionAttribute("usuarioId");
        if (usuarioId == null) {
            ctx.redirect("/login");
            return;
        }

        try {
            service.verificarEncargado(usuarioId);

            String token = ctx.sessionAttribute(TOKEN);
            if (token == null) {
                token = UUID.randomUUID().toString();
                ctx.sessionAttribute(TOKEN, token);
            }

            Aviso aviso = ctx.sessionAttribute(AVISO);
            ctx.sessionAttribute(AVISO, null);

            Map<String, Object> modelo = new HashMap<>();
            modelo.put("usuarioNombre", ctx.sessionAttribute("usuarioNombre"));
            modelo.put("mensaje",
                    aviso != null && !aviso.error() ? aviso.texto() : "");
            modelo.put("error",
                    aviso != null && aviso.error() ? aviso.texto() : "");
            modelo.put("token", token);
            ctx.render("estacionamientos/ingreso.jte", modelo);
        } catch (AccesoDenegadoException error) {
            ctx.status(HttpStatus.FORBIDDEN).result(error.getMessage());
        }
    }

    public void registrarIngreso(Context ctx) {
        procesar(ctx, usuarioId -> {
            var resultado = service.registrarIngreso(
                    usuarioId,
                    ctx.formParam("patente"),
                    leerAutorizacionId(ctx.formParam("autorizacionId")));

            return "Ingreso registrado correctamente: "
                    + resultado.patente()
                    + ", espacio "
                    + resultado.codigoEstacionamiento()
                    + ", "
                    + resultado.fechaHoraIngreso().format(FORMATO)
                    + (resultado.excepcional()
                    ? " (autorización excepcional)."
                    : " (reserva vigente).");
        });
    }

    public void autorizarIngreso(Context ctx) {
        procesar(ctx, usuarioId -> {
            var resultado =
                    service.autorizarIngreso(
                            usuarioId,
                            ctx.formParam("patente"),
                            ctx.formParam("codigo"),
                            ctx.formParam("motivo"));
            return "Autorización registrada. ID: "
                    + resultado.id()
                    + " para " + resultado.patente()
                    + " en " + resultado.codigoEstacionamiento()
                    + ". Vence el "
                    + resultado.vencimiento().format(FORMATO)
                    + ". Ingresa este ID en el formulario de ingreso.";
        });
    }

    private void procesar(Context ctx, Function<Long, String> operacion) {
        Long usuarioId = ctx.sessionAttribute("usuarioId");
        if (usuarioId == null) {
            ctx.redirect("/login");
            return;
        }

        try {
            service.verificarEncargado(usuarioId);

            String token = ctx.sessionAttribute(TOKEN);
            if (token == null || !token.equals(ctx.formParam("token"))) {
                ctx.status(HttpStatus.FORBIDDEN).result(
                        "Formulario inválido. Vuelve a abrir la página de ingreso.");
                return;
            }

            Aviso aviso = new Aviso(operacion.apply(usuarioId), false);
            ctx.sessionAttribute(AVISO, aviso);
        } catch (AccesoDenegadoException error) {
            ctx.status(HttpStatus.FORBIDDEN).result(error.getMessage());
            return;
        } catch (IllegalArgumentException error) {
            ctx.sessionAttribute(AVISO, new Aviso(error.getMessage(), true));
        } catch (RuntimeException error) {
            LOGGER.error(
                    "No se pudo registrar el ingreso de estacionamiento para el usuario {}",
                    usuarioId,
                    error);
            ctx.sessionAttribute(
                    AVISO,
                    new Aviso(
                            "No se pudo completar la operación. Inténtalo nuevamente.",
                            true));
        }

        ctx.redirect(
                RUTA,
                HttpStatus.SEE_OTHER);
    }

    private Long leerAutorizacionId(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }

        try {
            long id = Long.parseLong(valor.strip());
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException ignored) {
        }

        throw new IllegalArgumentException(
                "El ID de autorización no es válido.");
    }

    private record Aviso(String texto, boolean error) {
    }
}
