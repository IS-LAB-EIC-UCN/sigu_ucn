package cl.ucn.app.controller;

import cl.ucn.app.model.Reserva;
import cl.ucn.app.security.AutorizacionAdmin;
import cl.ucn.app.service.AdminReservaService;
import cl.ucn.app.service.EspacioService;
import cl.ucn.app.service.ReservaException;
import io.javalin.http.Context;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Controlador del panel de administración para aprobar o rechazar reservas
 * pendientes (HU-02, RF-07).
 */
public class AdminReservasController {

    private static final Logger log = LoggerFactory.getLogger(AdminReservasController.class);
    private static final String RUTA_PENDIENTES = "/reservas/admin/pendientes";

    private static final List<String> ESTADOS = List.of("PENDIENTE", "APROBADA", "RECHAZADA", "CANCELADA");

    private final AdminReservaService adminReservaService;
    private final EspacioService espacioService;

    public AdminReservasController(AdminReservaService adminReservaService, EspacioService espacioService) {
        this.adminReservaService = adminReservaService;
        this.espacioService = espacioService;
    }

    /**
     * RF-08 / RN-06: reservas de todos los usuarios, filtrables por sala, fecha y
     * estado. Solo ADMIN.
     */
    public void listarTodas(Context ctx) {
        if (!verificarAdmin(ctx)) {
            return;
        }

        Map<String, Object> model = new HashMap<>();

        model.put("title", "Todas las reservas - SIGU-UCN");
        model.put("usuarioNombre", ctx.sessionAttribute("usuarioNombre"));
        model.put("estados", ESTADOS);
        model.put("esAdmin", true);
        model.put("error", "");

        Long salaId = null;
        LocalDate fecha = null;
        String estado = null;

        try {
            salaId = parsearLong(ctx.queryParam("sala"));
            fecha = parsearFecha(ctx.queryParam("fecha"));
            estado = parsearEstado(ctx.queryParam("estado"));

            model.put("reservas",
                    adminReservaService.listarTodas(salaId, fecha, estado));

        } catch (ReservaException e) {
            model.put("reservas", List.of());
            model.put("error", e.getMessage());

        } catch (RuntimeException e) {
            log.error("Error inesperado al consultar el historial administrativo", e);

            model.put("reservas", List.of());
            model.put("error",
                    "No fue posible consultar las reservas. Intente nuevamente.");
        }

        try {
            model.put("salas", espacioService.listarDisponibles());

        } catch (RuntimeException e) {
            log.error("Error inesperado al listar salas", e);

            model.put("salas", List.of());
            model.put("error",
                    "No fue posible cargar las salas. Intente nuevamente.");
        }

        model.put("salaSeleccionada", salaId == null ? "" : String.valueOf(salaId));
        model.put("fechaSeleccionada", fecha == null ? "" : fecha.toString());
        model.put("estadoSeleccionado", estado == null ? "" : estado);

        ctx.render("reservas/admin/todas.jte", model);
    }

    public void listarPendientes(Context ctx) {
        if (!verificarAdmin(ctx)) {
            return;
        }

        Map<String, Object> model = new HashMap<>();

        model.put("title", "Reservas pendientes - SIGU-UCN");
        model.put("usuarioNombre", ctx.sessionAttribute("usuarioNombre"));
        model.put("mensaje", consumirFlash(ctx, "flashMensaje"));
        model.put("error", consumirFlash(ctx, "flashError"));
        model.put("esAdmin", true);

        try {
            List<Reserva> pendientes = adminReservaService.listarPendientes();

            model.put("reservas", pendientes);

        } catch (RuntimeException e) {
            log.error("Error inesperado al consultar reservas pendientes", e);

            model.put("reservas", List.of());
            model.put("error",
                    "No fue posible consultar las reservas pendientes. Intente nuevamente.");
        }

        ctx.render("reservas/admin/pendientes.jte", model);
    }

    public void aprobar(Context ctx) {
        if (!verificarAdmin(ctx)) {
            return;
        }

        try {
            Long reservaId = Long.valueOf(ctx.pathParam("id"));

            if (reservaId <= 0) {
                throw new NumberFormatException();
            }

            adminReservaService.aprobar(reservaId);
            ctx.sessionAttribute("flashMensaje", "Reserva aprobada.");

        } catch (NumberFormatException e) {
            ctx.sessionAttribute("flashError",
                    "Identificador de reserva inválido.");

        } catch (ReservaException e) {
            ctx.sessionAttribute("flashError", e.getMessage());

        } catch (Exception e) {
            log.error("Error inesperado al aprobar la reserva {}",
                    ctx.pathParam("id"), e);

            ctx.sessionAttribute("flashError",
                    "Ocurrió un error inesperado. Intente nuevamente.");
        }

        ctx.redirect(RUTA_PENDIENTES);
    }

    public void rechazar(Context ctx) {
        if (!verificarAdmin(ctx)) {
            return;
        }

        try {
            Long reservaId = Long.valueOf(ctx.pathParam("id"));

            if (reservaId <= 0) {
                throw new NumberFormatException();
            }

            String motivo = ctx.formParam("motivo");

            adminReservaService.rechazar(reservaId, motivo);
            ctx.sessionAttribute("flashMensaje", "Reserva rechazada.");

        } catch (NumberFormatException e) {
            ctx.sessionAttribute("flashError",
                    "Identificador de reserva inválido.");

        } catch (ReservaException e) {
            ctx.sessionAttribute("flashError", e.getMessage());

        } catch (Exception e) {
            log.error("Error inesperado al rechazar la reserva {}",
                    ctx.pathParam("id"), e);

            ctx.sessionAttribute("flashError",
                    "Ocurrió un error inesperado. Intente nuevamente.");
        }

        ctx.redirect(RUTA_PENDIENTES);
    }

    private boolean verificarAdmin(Context ctx) {
        Long usuarioId = ctx.sessionAttribute("usuarioId");
        if (usuarioId == null) {
            ctx.redirect("/login");
            return false;
        }
        String usuarioRol = ctx.sessionAttribute("usuarioRol");
        if (!AutorizacionAdmin.esAdmin(usuarioRol)) {
            Map<String, Object> model = new HashMap<>();
            model.put("title", "Acceso denegado - SIGU-UCN");
            model.put("usuarioNombre", ctx.sessionAttribute("usuarioNombre"));
            model.put("esAdmin", false);
            ctx.status(403).render("reservas/admin/acceso-denegado.jte", model);
            return false;
        }
        return true;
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
            throw new ReservaException(
                    "El identificador de la sala no es válido.");
        }
    }

    private LocalDate parsearFecha(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }

        try {
            return LocalDate.parse(valor.trim());

        } catch (DateTimeParseException e) {
            throw new ReservaException(
                    "La fecha ingresada no es válida.");
        }
    }

    private String parsearEstado(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }

        if (!ESTADOS.contains(valor.trim())) {
            throw new ReservaException(
                    "El estado seleccionado no es válido.");
        }

        return valor.trim();
    }

    private String consumirFlash(Context ctx, String clave) {
        String valor = ctx.sessionAttribute(clave);
        ctx.sessionAttribute(clave, null);
        return valor == null ? "" : valor;
    }

}
