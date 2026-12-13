package cl.ucn.app.controller;

import cl.ucn.app.security.AutorizacionAdmin;

import cl.ucn.app.model.Reserva;
import cl.ucn.app.service.EspacioService;
import cl.ucn.app.service.ReservaException;
import cl.ucn.app.service.ReservaService;
import io.javalin.http.Context;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class MisReservasController {
    private static final Logger LOG = LoggerFactory.getLogger(MisReservasController.class);

    private static final List<String> ESTADOS = List.of("PENDIENTE", "APROBADA", "RECHAZADA", "CANCELADA");
    private final EspacioService espacioService;
    private final ReservaService reservaService;

    public MisReservasController(EspacioService espacioService, ReservaService reservaService) {
        this.espacioService = espacioService;
        this.reservaService = reservaService;
    }

    public void misReservas(Context ctx) {
        Long usuarioId = ctx.sessionAttribute("usuarioId");
        String usuarioNombre = ctx.sessionAttribute("usuarioNombre");

        if (usuarioId == null) {
            ctx.redirect("/login");
            return;
        }

        Long salaId = null;
        LocalDate fecha = null;
        String estado = null;

        try {
            salaId = parsearLong(ctx.queryParam("sala"));
            fecha = parsearFecha(ctx.queryParam("fecha"));
            estado = parsearEstado(ctx.queryParam("estado"));

        } catch (ReservaException e) {
            ctx.sessionAttribute("flashError", e.getMessage());
            ctx.redirect("/reservas/mis-reservas");
            return;
        }
        Map<String, Object> model = new HashMap<>();

        model.put("title", "Mis reservas - SIGU-UCN");
        model.put("usuarioNombre", usuarioNombre);
        model.put("estados", ESTADOS);
        model.put("salaSeleccionada", salaId == null ? "" : String.valueOf(salaId));
        model.put("fechaSeleccionada", fecha == null ? "" : fecha.toString());
        model.put("estadoSeleccionado", estado == null ? "" : estado);
        model.put("mensaje", consumirFlash(ctx, "flashMensaje"));
        model.put("error", consumirFlash(ctx, "flashError"));
        model.put("esAdmin", AutorizacionAdmin.esAdmin(ctx.sessionAttribute("usuarioRol")));

        try {
            List<Reserva> reservas = reservaService.listarMisReservas(
                    usuarioId, salaId, fecha, estado);

            Set<Long> idsCancelables = reservas.stream()
                    .filter(reservaService::puedeCancelarse)
                    .map(Reserva::getId)
                    .collect(Collectors.toSet());

            model.put("reservas", reservas);
            model.put("idsCancelables", idsCancelables);
            model.put("salas", espacioService.listarDisponibles());

        } catch (RuntimeException e) {
            LOG.error(
                    "Error inesperado al consultar reservas del usuario {}",
                    usuarioId, e);

            model.put("reservas", List.of());
            model.put("idsCancelables", Set.of());
            model.put("salas", List.of());
            model.put("error",
                    "No fue posible consultar las reservas. Intente nuevamente.");
        }

        ctx.render("reservas/mis-reservas.jte", model);
    }

    public void cancelar(Context ctx) {
        Long usuarioId = ctx.sessionAttribute("usuarioId");

        if (usuarioId == null) {
            ctx.redirect("/login");
            return;
        }
        try {
            Long reservaId = Long.valueOf(ctx.pathParam("id"));

            if (reservaId <= 0) {
                throw new NumberFormatException();
            }

            reservaService.cancelar(reservaId, usuarioId);

            ctx.sessionAttribute(
                    "flashMensaje",
                    "La reserva fue cancelada y el horario quedó libre.");

        } catch (NumberFormatException e) {
            ctx.sessionAttribute(
                    "flashError",
                    "El identificador de la reserva no es válido.");
        } catch (ReservaException e) {
            ctx.sessionAttribute("flashError", e.getMessage());

        } catch (RuntimeException e) {
            LOG.error(
                    "Error inesperado al cancelar una reserva del usuario {}",
                    usuarioId, e);

            ctx.sessionAttribute(
                    "flashError",
                    "No fue posible cancelar la reserva. Intente nuevamente.");
        }

        ctx.redirect("/reservas/mis-reservas");
    }

    private String consumirFlash(Context ctx, String clave) {
        String valor = ctx.sessionAttribute(clave);
        ctx.sessionAttribute(clave, null);
        return valor == null ? "" : valor;
    }

    private Long parsearLong(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }

        try {
            Long id = Long.valueOf(valor.trim());

            if (id <= 0) {
                throw new NumberFormatException();
            }

            return id;

        } catch (NumberFormatException e) {
            throw new ReservaException("El identificador de la sala no es válido.");
        }
    }

    private LocalDate parsearFecha(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }

        try {
            return LocalDate.parse(valor.trim());

        } catch (DateTimeParseException e) {
            throw new ReservaException("La fecha ingresada no es válida.");
        }
    }

    private String parsearEstado(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }

        if (!ESTADOS.contains(valor.trim())) {
            throw new ReservaException("El estado seleccionado no es válido.");
        }

        return valor.trim();
    }
}