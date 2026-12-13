package cl.ucn.app.controller;

import cl.ucn.app.security.AutorizacionAdmin;

import cl.ucn.app.repository.EspacioRepository;
import cl.ucn.app.service.Disponibilidad;
import cl.ucn.app.service.DisponibilidadService;
import cl.ucn.app.service.ReservaException;
import io.javalin.http.Context;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Objects;

public class DisponibilidadController {

    private static final Logger log = LoggerFactory.getLogger(DisponibilidadController.class);

    private final DisponibilidadService disponibilidadService;
    private final EspacioRepository espacioRepository;

    public DisponibilidadController(DisponibilidadService disponibilidadService,
            EspacioRepository espacioRepository) {
        this.disponibilidadService = Objects.requireNonNull(disponibilidadService);
        this.espacioRepository = Objects.requireNonNull(espacioRepository);
    }

    public void consultar(Context ctx) {
        Long usuarioId = ctx.sessionAttribute("usuarioId");
        String usuarioNombre = ctx.sessionAttribute("usuarioNombre");
        if (usuarioId == null) {
            ctx.redirect("/login");
            return;
        }

        String salaParam = ctx.queryParam("sala");
        String fechaParam = ctx.queryParam("fecha");

        Long salaId = null;
        LocalDate fecha = LocalDate.now();
        Disponibilidad disponibilidad = null;
        String error = "";
        boolean parametrosValidos = true;

        if (salaParam != null && !salaParam.isBlank()) {
            try {
                salaId = Long.valueOf(salaParam.trim());

                if (salaId <= 0) {
                    throw new NumberFormatException();
                }

            } catch (NumberFormatException e) {
                salaId = null;
                error = "El identificador de la sala no es válido.";
                parametrosValidos = false;
            }
        }

        if (fechaParam != null && !fechaParam.isBlank()) {
            try {
                fecha = LocalDate.parse(fechaParam.trim());
            } catch (DateTimeParseException e) {
                error = "La fecha ingresada no es válida.";
                parametrosValidos = false;
            }
        }

        if (parametrosValidos && salaId != null) {
            try {
                disponibilidad = disponibilidadService.consultar(salaId, fecha);
            } catch (ReservaException e) {
                error = e.getMessage();
            } catch (Exception e) {
                log.error("Error inesperado al consultar disponibilidad para sala={} y fecha={}", salaId, fecha, e);
                error = "No se pudo consultar la disponibilidad en este momento. Intente nuevamente.";
            }
        }

        Map<String, Object> model = new HashMap<>();
        model.put("title", "Disponibilidad de salas - SIGU-UCN");
        model.put("usuarioNombre", usuarioNombre);

        try {
            model.put("salas", espacioRepository.findDisponibles());

        } catch (RuntimeException e) {
            log.error("Error inesperado al listar las salas disponibles", e);

            model.put("salas", List.of());
            disponibilidad = null;
            error = "No fue posible cargar las salas. Intente nuevamente.";
        }

        model.put("salaId", salaId);
        model.put("fecha", fecha);
        model.put("disponibilidad", disponibilidad);
        model.put("error", error);

        model.put("esAdmin", AutorizacionAdmin.esAdmin(ctx.sessionAttribute("usuarioRol")));
        ctx.render("reservas/disponibilidad.jte", model);
    }
}
