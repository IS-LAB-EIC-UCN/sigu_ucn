
package cl.ucn.app.controller;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import cl.ucn.app.service.ReservaEstacionamientoService;
import cl.ucn.app.service.ReservaEstacionamientoService.AccesoDenegadoException;
import cl.ucn.app.service.ReservaEstacionamientoService.ConflictoVehiculoException;
import cl.ucn.app.service.ReservaEstacionamientoService.VehiculoNoDisponibleException;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

public class EstacionamientoController {

    private static final Logger LOGGER = LoggerFactory.getLogger(EstacionamientoController.class);
    private static final String VEHICULO_NO_DISPONIBLE = "No se encontró el vehículo solicitado.";

    private final ReservaEstacionamientoService reservaService;

    public EstacionamientoController() {
        this(new ReservaEstacionamientoService());
    }

    public EstacionamientoController(ReservaEstacionamientoService reservaService) {
        this.reservaService = Objects.requireNonNull(reservaService);
    }

    public void consultarDisponibilidad(Context ctx) {
        ctx.header("Cache-Control", "no-store");
        ctx.contentType("application/json; charset=UTF-8");
        Long usuarioId = ctx.sessionAttribute("usuarioId");
        if (usuarioId == null) {
            responderError(ctx, HttpStatus.UNAUTHORIZED, "SESION_REQUERIDA", "Inicia sesión para consultar disponibilidad.");
            return;
        }

        try {
            long vehiculoId = Long.parseLong(parametroRequerido(ctx, "vehiculoId"));
            if (vehiculoId <= 0) {
                throw new IllegalArgumentException("El identificador del vehículo debe ser positivo.");
            }
            LocalDateTime inicio = LocalDateTime.parse(parametroRequerido(ctx, "fechaHoraInicio"));
            LocalDateTime fin = LocalDateTime.parse(parametroRequerido(ctx, "fechaHoraFin"));

            var disponibles = reservaService.consultarDisponibilidad(usuarioId, vehiculoId, inicio, fin);
            ctx.status(HttpStatus.OK).result(DisponibilidadJson.estacionamientos(disponibles));
        } catch (AccesoDenegadoException error) {
            responderError(ctx, HttpStatus.FORBIDDEN, "ACCESO_DENEGADO", "Tu cuenta no tiene acceso a esta consulta.");
        } catch (VehiculoNoDisponibleException error) {
            responderError(ctx, HttpStatus.NOT_FOUND, "VEHICULO_NO_DISPONIBLE", VEHICULO_NO_DISPONIBLE);
        } catch (ConflictoVehiculoException error) {
            responderError(ctx, HttpStatus.CONFLICT, "VEHICULO_CONFLICTO", error.getMessage());
        } catch (DateTimeParseException | IllegalArgumentException error) {
            responderError(ctx, HttpStatus.BAD_REQUEST, "PARAMETROS_INVALIDOS", "Revisa el vehículo y el intervalo solicitado.");
        } catch (RuntimeException error) {
            LOGGER.error("No se pudo consultar disponibilidad para el usuario {}", usuarioId, error);
            responderError(ctx, HttpStatus.INTERNAL_SERVER_ERROR, "ERROR_INTERNO",
                    "No se pudo consultar la disponibilidad. Inténtalo nuevamente.");
        }
    }

    private String parametroRequerido(Context ctx, String nombre) {
        var valores = ctx.queryParams(nombre);
        if (valores.size() != 1 || valores.getFirst().isBlank()) {
            throw new IllegalArgumentException("El parámetro " + nombre + " requiere un único valor.");
        }
        return valores.getFirst();
    }

    private void responderError(Context ctx, HttpStatus estado, String codigo, String mensaje) {
        ctx.status(estado).result(DisponibilidadJson.error(codigo, mensaje));
    }

    public void registrarReserva(Context ctx) {

        Long usuarioId = ctx.sessionAttribute("usuarioId");

        if (usuarioId == null) {
            ctx.redirect("/login");
            return;
        }

        if (!TokenEstacionamiento.validar(ctx)) {
            return;
        }

        try {
            Long vehiculoId = Long.valueOf(ctx.formParam("vehiculoId"));
            Long estacionamientoId = Long.valueOf(ctx.formParam("estacionamientoId"));

            LocalDateTime inicio = LocalDateTime.parse(
                    ctx.formParam("fechaHoraInicio"));

            LocalDateTime fin = LocalDateTime.parse(
                    ctx.formParam("fechaHoraFin"));

            reservaService.registrarReserva(
                    usuarioId,
                    vehiculoId,
                    estacionamientoId,
                    inicio,
                    fin
            );

            ctx.redirect("/estacionamientos/vehiculos/nuevo?reserva=1");

        } catch (AccesoDenegadoException e) {
            mostrarError(ctx, e.getMessage());
        } catch (VehiculoNoDisponibleException e) {
            mostrarError(ctx, VEHICULO_NO_DISPONIBLE);
        } catch (DateTimeParseException | NumberFormatException | NullPointerException e) {
            mostrarError(ctx, "Revisa el vehículo, el estacionamiento y las fechas de la reserva.");
        } catch (IllegalArgumentException e) {
            mostrarError(ctx, e.getMessage());
        } catch (RuntimeException e) {
            LOGGER.error("No se pudo registrar la reserva del usuario {}", usuarioId, e);
            mostrarError(ctx, "No se pudo guardar la reserva. Inténtalo nuevamente.");
        }
    }

    private void mostrarError(Context ctx, String mensaje) {
        ctx.sessionAttribute("reservaError", mensaje);
        ctx.redirect("/estacionamientos/vehiculos/nuevo?errorReserva=1");
    }
}
