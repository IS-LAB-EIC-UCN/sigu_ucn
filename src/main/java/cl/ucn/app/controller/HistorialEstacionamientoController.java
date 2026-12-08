
package cl.ucn.app.controller;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import cl.ucn.app.model.Usuario;
import cl.ucn.app.repository.UsuarioRepository;
import cl.ucn.app.service.HistorialEstacionamientoService;
import cl.ucn.app.service.HistorialEstacionamientoService.AccesoDenegadoException;
import cl.ucn.app.service.HistorialEstacionamientoService.Historial;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

public class HistorialEstacionamientoController {

    private final HistorialEstacionamientoService service;
    private final UsuarioRepository usuarioRepository;

    public HistorialEstacionamientoController() {
        this(
            new HistorialEstacionamientoService(),
            new UsuarioRepository()
        );
    }

    public HistorialEstacionamientoController(
            HistorialEstacionamientoService service,
            UsuarioRepository usuarioRepository) {

        this.service = Objects.requireNonNull(service);
        this.usuarioRepository = Objects.requireNonNull(usuarioRepository);
    }

    public void mostrar(Context ctx) {
        Long usuarioSesion = ctx.sessionAttribute("usuarioId");

        if (usuarioSesion == null) {
            ctx.redirect("/login");
            return;
        }

        try {
            String usuarioParam = ctx.queryParam("usuarioId");
            String patente = ctx.queryParam("patente");
            String desdeParam = ctx.queryParam("fechaDesde");
            String hastaParam = ctx.queryParam("fechaHasta");

            Long usuarioFiltro = leerId(usuarioParam);
            LocalDate fechaDesde = leerFecha(desdeParam);
            LocalDate fechaHasta = leerFecha(hastaParam);

            Historial historial = service.consultar(
                usuarioSesion,
                usuarioFiltro,
                patente,
                fechaDesde,
                fechaHasta
            );

            List<Usuario> usuarios = historial.puedeVerTodos()
                ? usuarioRepository.findAll().stream()
                    .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                    .toList()
                : List.of();

            Map<String, Object> modelo = new HashMap<>();
            modelo.put("usuarioNombre", ctx.sessionAttribute("usuarioNombre"));
            modelo.put("historial", historial);
            modelo.put("usuarios", usuarios);
            modelo.put("usuarioFiltro", usuarioParam == null ? "" : usuarioParam);
            modelo.put("patente", patente == null ? "" : patente);
            modelo.put("fechaDesde", desdeParam == null ? "" : desdeParam);
            modelo.put("fechaHasta", hastaParam == null ? "" : hastaParam);
            modelo.put("error", "");

            ctx.render("estacionamientos/historial.jte", modelo);

        } catch (AccesoDenegadoException error) {
            ctx.status(HttpStatus.FORBIDDEN).result(error.getMessage());

        } catch (IllegalArgumentException | DateTimeParseException error) {
            ctx.status(HttpStatus.BAD_REQUEST).result(
                error.getMessage() == null
                    ? "Los filtros ingresados no son válidos."
                    : error.getMessage()
            );
        }
    }

    private Long leerId(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }

        try {
            Long id = Long.valueOf(valor);

            if (id <= 0) {
                throw new IllegalArgumentException("El usuario seleccionado no es válido.");
            }

            return id;
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException("El usuario seleccionado no es válido.");
        }
    }

    private LocalDate leerFecha(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }

        try {
            return LocalDate.parse(valor);
        } catch (DateTimeParseException error) {
            throw new IllegalArgumentException("Una de las fechas ingresadas no es válida.");
        }
    }
}
