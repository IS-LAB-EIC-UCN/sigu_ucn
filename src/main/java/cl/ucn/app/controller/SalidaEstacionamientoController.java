package cl.ucn.app.controller;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import cl.ucn.app.service.IngresoEstacionamientoService.AccesoDenegadoException;
import cl.ucn.app.service.SalidaEstacionamientoService;
import cl.ucn.app.service.SalidaEstacionamientoService.OcupacionActiva;
import cl.ucn.app.service.SalidaEstacionamientoService.ResultadoSalida;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

/**
 * HU-07-05: controlador de salida, solo para el encargado de estacionamiento.
 */
public class SalidaEstacionamientoController {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(SalidaEstacionamientoController.class);

    private static final String RUTA = "/estacionamientos/salida";
    private static final String AVISO = "avisoSalida";
    private static final String TOKEN = "tokenSalida";

    private static final DateTimeFormatter FORMATO =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private static final DateTimeFormatter FORMATO_HORA =
            DateTimeFormatter.ofPattern("HH:mm");

    private final SalidaEstacionamientoService service;

    public SalidaEstacionamientoController() {
        this(new SalidaEstacionamientoService());
    }

    public SalidaEstacionamientoController(
            SalidaEstacionamientoService service) {
        this.service = Objects.requireNonNull(service);
    }

    public void mostrarFormulario(Context ctx) {
        Long usuarioId = ctx.sessionAttribute("usuarioId");
        if (usuarioId == null) {
            ctx.redirect("/login");
            return;
        }

        try {
            List<OcupacionActiva> ocupaciones =
                    service.listarOcupacionesActivas(usuarioId);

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
            modelo.put("advertencia",
                    aviso != null ? aviso.advertencia() : "");
            modelo.put("token", token);
            modelo.put("ocupaciones", ocupaciones);
            ctx.render("estacionamientos/salida.jte", modelo);

        } catch (AccesoDenegadoException error) {
            ctx.status(HttpStatus.FORBIDDEN).result(error.getMessage());
        }
    }

    public void registrarSalida(Context ctx) {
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
                        "Formulario inválido. Vuelve a abrir la página de salida.");
                return;
            }

            ResultadoSalida resultado = service.registrarSalida(
                    usuarioId, ctx.formParam("patente"));

            ctx.sessionAttribute(AVISO, new Aviso(
                    mensajeExito(resultado), false, advertencia(resultado)));

        } catch (AccesoDenegadoException error) {
            ctx.status(HttpStatus.FORBIDDEN).result(error.getMessage());
            return;
        } catch (IllegalArgumentException error) {
            ctx.sessionAttribute(AVISO, new Aviso(error.getMessage(), true, ""));
        } catch (RuntimeException error) {
            LOGGER.error(
                    "No se pudo registrar la salida de estacionamiento para el usuario {}",
                    usuarioId,
                    error);
            ctx.sessionAttribute(AVISO, new Aviso(
                    "No se pudo completar la operación. Inténtalo nuevamente.",
                    true, ""));
        }

        ctx.redirect(RUTA, HttpStatus.SEE_OTHER);
    }

    private String mensajeExito(ResultadoSalida r) {
        return "Salida registrada correctamente: "
                + r.patente()
                + " liberó el espacio "
                + r.codigoEstacionamiento()
                + ". Ingreso: " + r.fechaHoraIngreso().format(FORMATO)
                + ", salida: " + r.fechaHoraSalida().format(FORMATO)
                + ". Tiempo de uso: "
                + SalidaEstacionamientoService.formatearMinutos(r.minutosUso())
                + ".";
    }

    private String advertencia(ResultadoSalida r) {
        StringBuilder texto = new StringBuilder();

        if (r.conSobretiempo()) {
            texto.append("Sobretiempo: el vehículo salió ")
                    .append(SalidaEstacionamientoService
                            .formatearMinutos(r.minutosSobretiempo()))
                    .append(" después del término de su reserva.");
        }

        if (r.afectoOtraReserva()) {
            if (!texto.isEmpty()) {
                texto.append(' ');
            }
            texto.append("Había otra reserva en este espacio desde las ")
                    .append(r.inicioReservaAfectada().format(FORMATO_HORA))
                    .append("; coordina con su titular.");
        }

        return texto.toString();
    }

    private record Aviso(String texto, boolean error, String advertencia) {
    }
}
