package cl.ucn.app.controller.soporte;

import cl.ucn.app.model.soporte.TecnicoDisponible;
import cl.ucn.app.model.soporte.EstadoTicket;
import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.model.soporte.PrioridadTicket;
import cl.ucn.app.service.soporte.TicketService;
import cl.ucn.app.service.UsuarioService;
import io.javalin.http.Context;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class SoporteController {
    private static final Logger LOG = LoggerFactory.getLogger(SoporteController.class);
    private final TicketService ticketService;
    private final UsuarioService usuarioService;

    public SoporteController() {
        this(new TicketService(), new UsuarioService());
    }

    SoporteController(TicketService ticketService) {
        this(ticketService, new UsuarioService());
    }

    SoporteController(TicketService ticketService, UsuarioService usuarioService) {
        this.ticketService = Objects.requireNonNull(ticketService);
        this.usuarioService = Objects.requireNonNull(usuarioService);
    }

    public void mostrarInicio(Context ctx) {Long usuarioId = ctx.sessionAttribute("usuarioId"); String nombre = ctx.sessionAttribute("usuarioNombre");
        if (usuarioId == null || nombre == null) {
            ctx.redirect("/login");
            return;
        }

        String token = ctx.sessionAttribute("soporteCsrf");

        if (token == null) {
            token = UUID.randomUUID().toString();
            ctx.sessionAttribute("soporteCsrf", token);
        }

        ctx.render("soporte/index.jte", Map.of(
                "title", "Soporte Técnico - SIGU-UCN",
                "usuarioNombre", nombre,
                "csrfToken", token,
                "esAdmin", ticketService.esAdministrador(usuarioId),
                "esTecnico", ticketService.esTecnico(usuarioId)
        ));
    }

    public void crearTicket(Context ctx) {
        if (!validarSesion(ctx) || !validarCsrf(ctx, ctx.formParam("csrfToken"))) {
            return;
        }

        ejecutar(ctx, () -> {
            Long usuarioId = ctx.sessionAttribute("usuarioId");

            Ticket ticket = ticketService.crearTicket(
                    ctx.formParam("titulo"),
                    ctx.formParam("descripcion"),
                    usuarioId);

            ctx.status(201).json(Map.of(
                    "exito", true,
                    "mensaje", "Ticket creado correctamente.",
                    "datos", Map.of("id", ticket.getId(), "estado", ticket.getEstado().name())
            ));
        });
    }

    public void listarTecnicos(Context ctx) {
        if (!validarSesion(ctx)) return;

        ejecutar(ctx, () -> {
            List<TecnicoDisponible> lista = ticketService.listarTecnicos(ctx.sessionAttribute("usuarioId"));
            responderOk(ctx, "Técnicos disponibles.", lista);
        });
    }

    public void listarPendientes(Context ctx) {
        if (!validarSesion(ctx)) return;

        ejecutar(ctx, () -> responderOk(ctx, "Tickets pendientes.",
                resumen(ticketService.listarPendientes(ctx.sessionAttribute("usuarioId")))));
    }

    public void asignarTecnico(Context ctx) {
        if (!validarSesion(ctx) || !validarCsrf(ctx, ctx.header("X-CSRF-Token"))) {
            return;
        }

        ejecutar(ctx, () -> {
            Long id = leerId(ctx);
            AsignacionRequest solicitud = leerCuerpo(ctx, AsignacionRequest.class);
            Long usuarioId = ctx.sessionAttribute("usuarioId");
            Ticket ticket = ticketService.asignarTecnico(id, solicitud.tecnicoId(), usuarioId);
            responderOk(ctx, "Ticket asignado correctamente.",
                    Map.of("id", ticket.getId(), "tecnicoId", solicitud.tecnicoId(), "estado", ticket.getEstado().name()
                    ));
        });
    }

    public void listarAsignados(Context ctx) {
        if (!validarSesion(ctx)) return;

        ejecutar(ctx, () -> responderOk(ctx, "Tickets asignados.",
                resumen(ticketService.listarAsignados(ctx.sessionAttribute("usuarioId")))));
    }

    public void listarEnResolucion(Context ctx) {
        if (!validarSesion(ctx)) return;

        ejecutar(ctx, () -> responderOk(ctx, "Tickets en resolución.",
                resumen(ticketService.listarEnResolucion(ctx.sessionAttribute("usuarioId")))));
    }

    public void iniciarResolucion(Context ctx) {
        if (!validarSesion(ctx) || !validarCsrf(ctx, ctx.header("X-CSRF-Token"))) {
            return;
        }

        ejecutar(ctx, () -> {
            Long id = leerId(ctx);
            Long usuarioId = ctx.sessionAttribute("usuarioId");
            Ticket ticket = ticketService.iniciarResolucion(id, usuarioId);
            responderOk(ctx, "El ticket ahora está en resolución.",
                    Map.of("id", ticket.getId(), "estado", ticket.getEstado().name()));
        });
    }

    public void cerrarTicket(Context ctx) {
        if (!validarSesion(ctx) || !validarCsrf(ctx, ctx.header("X-CSRF-Token"))) {
            return;
        }

        ejecutar(ctx, () -> {
            Long id = leerId(ctx);
            CierreRequest solicitud = leerCuerpo(ctx, CierreRequest.class);
            Long usuarioId = ctx.sessionAttribute("usuarioId");
            Ticket ticket = ticketService.cerrarTicket(id, usuarioId, solicitud.resolucion());
            responderOk(ctx, "Ticket cerrado correctamente.",
                    Map.of("id", ticket.getId(), "estado", ticket.getEstado().name()));
        });
    }

    public void listarCategorias(Context ctx) {
        if (!validarSesion(ctx)) return;

        ejecutar(ctx, () -> responderOk(ctx, "Categorías disponibles.",
                ticketService.listarCategorias(ctx.sessionAttribute("usuarioId"))));
    }

    public void clasificarTicket(Context ctx) {
        if (!validarSesion(ctx) || !validarCsrf(ctx, ctx.header("X-CSRF-Token"))) {
            return;
        }

        ejecutar(ctx, () -> {
            Long id = leerId(ctx);
            ClasificacionRequest solicitud = leerCuerpo(ctx, ClasificacionRequest.class);
            Long usuarioId = ctx.sessionAttribute("usuarioId");
            Ticket ticket = ticketService.clasificarTicket(id, solicitud.categoriaId(), usuarioId);
            responderOk(ctx, "Ticket clasificado correctamente.", Map.of(
                    "id", ticket.getId(), "estado", ticket.getEstado().name(),
                    "categoria", ticket.getCategoria().getNombre()));
        });
    }

    public void definirPrioridad(Context ctx) {
        if (!validarSesion(ctx) || !validarCsrf(ctx, ctx.header("X-CSRF-Token"))) {
            return;
        }

        ejecutar(ctx, () -> {
            Long id = leerId(ctx);
            PrioridadRequest solicitud = leerCuerpo(ctx, PrioridadRequest.class);
            Long usuarioId = ctx.sessionAttribute("usuarioId");
            Ticket ticket = ticketService.definirPrioridad(id, leerPrioridad(solicitud.prioridad()), usuarioId);
            responderOk(ctx, "Prioridad guardada correctamente.", Map.of(
                    "id", ticket.getId(), "estado", ticket.getEstado().name(),
                    "prioridad", ticket.getPrioridad().name()));
        });
    }

    public void listarTicketsParaComentarios(Context ctx) {
        if (!validarSesion(ctx)) return;

        ejecutar(ctx, () -> responderOk(
                ctx, "Tickets disponibles para comentarios.",
                resumen(ticketService.listarTicketsParaComentarios(ctx.sessionAttribute("usuarioId")
                ))
        ));
    }

    public void listarComentarios(Context ctx) {
        if (!validarSesion(ctx)) return;

        ejecutar(ctx, () -> responderOk(
                ctx, "Comentarios del ticket.",
                ticketService.listarComentarios(leerId(ctx), ctx.sessionAttribute("usuarioId")
                )
        ));
    }

    public void agregarComentario(Context ctx) {
        if (!validarSesion(ctx) || !validarCsrf(ctx, ctx.header("X-CSRF-Token"))) {return;}

        ejecutar(ctx, () -> {
            Long id = leerId(ctx);
            ComentarioRequest solicitud = leerCuerpo(ctx, ComentarioRequest.class);
            Long usuarioId = ctx.sessionAttribute("usuarioId");

            var comentario = ticketService.agregarComentario(id, solicitud.contenido(), usuarioId);

            ctx.status(201).json(Map.of(
                    "exito", true,
                    "mensaje", "Comentario agregado correctamente.",
                    "datos", comentario
            ));
        });
    }

    public void listarHistorial(Context ctx) {
        if (!validarSesion(ctx)) return;
        ejecutar(ctx, () -> responderOk(ctx, "Historial del ticket.",
                ticketService.listarHistorial(leerId(ctx), ctx.sessionAttribute("usuarioId"))));
    }

    public void filtrarTickets(Context ctx) {
        if (!validarSesion(ctx)) return;
        ejecutar(ctx, () -> {
            Long tecnicoId = leerLongOpcional(ctx.queryParam("tecnicoId"), "Técnico");
            responderOk(ctx, "Tickets filtrados.", resumen(ticketService.filtrar(
                    ctx.sessionAttribute("usuarioId"), leerEnum(ctx.queryParam("estado"), EstadoTicket.class),
                    leerEnum(ctx.queryParam("prioridad"), PrioridadTicket.class), tecnicoId)));
        });
    }

    public void registrarUsuario(Context ctx) {
        if (!validarSesion(ctx) || !validarCsrf(ctx, ctx.header("X-CSRF-Token"))) return;
        ejecutar(ctx, () -> {
            UsuarioRequest solicitud = leerCuerpo(ctx, UsuarioRequest.class);
            var usuario = usuarioService.registrar(ctx.sessionAttribute("usuarioId"), solicitud.rut(),
                    solicitud.nombre(), solicitud.correo(), solicitud.password(), solicitud.rol());
            ctx.status(201).json(Map.of("exito", true, "mensaje", "Usuario registrado correctamente.",
                    "datos", Map.of("id", usuario.getId(), "rut", usuario.getRut(),
                            "nombre", usuario.getNombre(), "correo", usuario.getCorreo(),
                            "rol", usuario.getRol().getNombre())));
        });
    }

    record ComentarioRequest(String contenido) {}
    record UsuarioRequest(String rut, String nombre, String correo, String password, String rol) {}

    private <E extends Enum<E>> E leerEnum(String valor, Class<E> tipo) {
        if (valor == null || valor.isBlank()) return null;
        try { return Enum.valueOf(tipo, valor.trim().toUpperCase(java.util.Locale.ROOT)); }
        catch (IllegalArgumentException e) { throw new IllegalArgumentException("Filtro " + tipo.getSimpleName() + " no válido."); }
    }

    private Long leerLongOpcional(String valor, String campo) {
        if (valor == null || valor.isBlank()) return null;
        try { return Long.parseLong(valor); }
        catch (NumberFormatException e) { throw new IllegalArgumentException(campo + " no válido."); }
    }

    private PrioridadTicket leerPrioridad(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("La prioridad es obligatoria.");
        }
        try {
            return PrioridadTicket.valueOf(valor);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("La prioridad debe ser BAJA, MEDIA, ALTA o URGENTE.");
        }
    }

    record PrioridadRequest(String prioridad) {}

    private record ClasificacionRequest(Long categoriaId) {}

    private record AsignacionRequest(Long tecnicoId) {}

    private record CierreRequest(String resolucion) {}

    private List<Map<String, Object>> resumen(List<Ticket> tickets) {
        return tickets.stream()
                .map(ticket -> Map.<String, Object>of(
                        "id", ticket.getId(),
                        "titulo", ticket.getTitulo(),
                        "estado", ticket.getEstado().name(),
                        "categoria", ticket.getCategoria() == null ? "Sin clasificar" : ticket.getCategoria().getNombre(),
                        "prioridad", ticket.getPrioridad() == null ? "Sin definir" : ticket.getPrioridad().name()
                )).toList();
    }

    private boolean validarSesion(Context ctx) {
        if (ctx.sessionAttribute("usuarioId") != null) {
            return true;
        }

        responderError(ctx, 401, "Debe iniciar sesión.");
        return false;
    }

    private boolean validarCsrf(Context ctx, String recibido) {
        String esperado = ctx.sessionAttribute("soporteCsrf");

        if (esperado != null && esperado.equals(recibido)) {
            return true;
        }

        responderError(ctx, 403, "Solicitud no autorizada.");
        return false;
    }

    private void ejecutar(Context ctx, Runnable operacion) {
        try {
            operacion.run();
        } catch (SecurityException e) {
            responderError(ctx, 403, e.getMessage());
        } catch (java.util.NoSuchElementException e) {
            responderError(ctx, 404, e.getMessage());
        } catch (IllegalStateException e) {
            responderError(ctx, 409, e.getMessage());
        } catch (IllegalArgumentException | io.javalin.http.BadRequestResponse e) {
            responderError(ctx, 400, "Los datos enviados no son válidos: " + e.getMessage());
        } catch (Exception e) {
            LOG.error("Error en módulo de soporte", e);
            responderError(ctx, 500, "Ocurrió un error interno.");
        }
    }

    private Long leerId(Context ctx) {
        try {
            return Long.parseLong(ctx.pathParam("id"));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Id de ticket no válido.");
        }
    }

    private <T> T leerCuerpo(Context ctx, Class<T> tipo) {
        try {
            return Objects.requireNonNull(ctx.bodyAsClass(tipo));
        } catch (Exception e) {
            throw new IllegalArgumentException("El cuerpo JSON no es válido.");
        }
    }

    private void responderOk(Context ctx, String mensaje, Object datos) {
        ctx.status(200).json(Map.of("exito", true, "mensaje", mensaje, "datos", datos));
    }

    private void responderError(Context ctx, int estado, String mensaje) {
        ctx.status(estado).json(Map.of("exito", false, "mensaje", mensaje, "datos", Map.of()));
    }
}
