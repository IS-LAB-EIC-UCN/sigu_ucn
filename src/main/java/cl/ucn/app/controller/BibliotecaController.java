package cl.ucn.app.controller;

import cl.ucn.app.dto.EstadoLectorDTO;
import cl.ucn.app.model.*;
import cl.ucn.app.service.*;
import io.javalin.http.Context;
import jakarta.persistence.PersistenceException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Controlador principal de operaciones de mesón, préstamos, devoluciones, historial y estado de lectores.
 * Depende de interfaces segregadas ({@link CatalogoService}, {@link PrestamoService},
 * {@link MultaService}, {@link LectorService}) inyectadas por constructor (DIP, ISP).
 */
public class BibliotecaController {

    private static final Map<String, String> MENSAJES_EXITO = Map.of(
            "lector", "Lector registrado correctamente.",
            "libro", "Libro y ejemplares incorporados al catálogo.",
            "prestamo", "Préstamo registrado. Revisa la fecha límite en tus préstamos activos.",
            "devolucion", "Devolución registrada. Si hubo atraso, se generó la multa y se bloqueó al lector.",
            "pago", "Pago de multa registrado. Si no quedan multas pendientes, el lector fue habilitado."
    );

    private final CatalogoService catalogoService;
    private final PrestamoService prestamoService;
    private final MultaService multaService;
    private final LectorService lectorService;

    public BibliotecaController(CatalogoService catalogoService, PrestamoService prestamoService,
                                MultaService multaService, LectorService lectorService) {
        this.catalogoService = catalogoService;
        this.prestamoService = prestamoService;
        this.multaService = multaService;
        this.lectorService = lectorService;
    }

    public void showIndex(Context ctx) {
        if (BibliotecaAuthHelper.redirigirSiNoAutenticado(ctx)) return;

        String q = ctx.queryParam("q");
        List<Libro> libros = catalogoService.buscarLibros(q);
        Map<String, Object> model = construirModeloBase(ctx, libros, q);
        cargarDatosActorEnModelo(ctx, model);

        ctx.render("biblioteca/index.jte", model);
    }

    public void showHistorial(Context ctx) {
        if (BibliotecaAuthHelper.redirigirSiNoAutenticado(ctx)) return;

        boolean esBiblio = BibliotecaAuthHelper.esBibliotecario(ctx);
        String rutFiltro = esBiblio ? ctx.queryParam("rut") : null;
        String codigoFiltro = esBiblio ? ctx.queryParam("codigo") : null;
        EstadoPrestamo estado = parsearEstadoOpcional(ctx.queryParam("estado"));
        LocalDate fechaDesde = parsearFechaOpcional(ctx.queryParam("fechaDesde"), "fechaDesde");
        LocalDate fechaHasta = parsearFechaOpcional(ctx.queryParam("fechaHasta"), "fechaHasta");

        Long lectorId = resolverLectorIdParaHistorial(ctx, esBiblio, rutFiltro);
        List<Prestamo> prestamos = (lectorId != null && lectorId == -1L)
                ? List.of()
                : prestamoService.consultarHistorial(lectorId, codigoFiltro, estado, fechaDesde, fechaHasta);

        Map<String, Object> model = new HashMap<>();
        model.put("title", "Historial de Préstamos - SIGU-UCN");
        model.put("usuarioNombre", ctx.sessionAttribute("usuarioNombre"));
        model.put("usuarioRol", ctx.sessionAttribute("usuarioRol"));
        model.put("esBibliotecario", esBiblio);
        model.put("prestamos", prestamos);
        model.put("rutFiltro", rutFiltro != null ? rutFiltro : "");
        model.put("codigoFiltro", codigoFiltro != null ? codigoFiltro : "");
        model.put("estadoFiltro", estado != null ? estado.name() : "");
        model.put("fechaDesde", ctx.queryParam("fechaDesde") != null ? ctx.queryParam("fechaDesde") : "");
        model.put("fechaHasta", ctx.queryParam("fechaHasta") != null ? ctx.queryParam("fechaHasta") : "");
        model.put("hoy", LocalDate.now());

        ctx.render("biblioteca/historial.jte", model);
    }

    public void showEstadoLector(Context ctx) {
        if (BibliotecaAuthHelper.redirigirSiNoAutenticado(ctx)) return;
        BibliotecaAuthHelper.exigirRolBibliotecario(ctx);

        String rut = ctx.queryParam("rut");
        EstadoLectorDTO estado = (rut != null && !rut.isBlank())
                ? multaService.consultarEstadoLectorPorRut(rut)
                : null;

        Map<String, Object> model = new HashMap<>();
        model.put("title", "Estado del Lector y Multas - SIGU-UCN");
        model.put("usuarioNombre", ctx.sessionAttribute("usuarioNombre"));
        model.put("usuarioRol", ctx.sessionAttribute("usuarioRol"));
        model.put("esBibliotecario", true);
        model.put("rutBuscado", rut != null ? rut : "");
        model.put("estadoLector", estado);
        model.put("mensajeExito", obtenerMensajeExito(ctx.queryParam("success")));
        model.put("hoy", LocalDate.now());

        ctx.render("biblioteca/estado-lector.jte", model);
    }

    public void registrarLector(Context ctx) {
        BibliotecaAuthHelper.exigirRolBibliotecario(ctx);

        String rut = ctx.formParam("rut");
        String nombre = ctx.formParam("nombre");
        String correo = ctx.formParam("correo");
        TipoLector tipo = parsearTipoLector(ctx.formParam("tipo"));

        lectorService.registrarLector(rut, nombre, correo, tipo);
        ctx.redirect("/biblioteca?success=lector");
    }

    public void solicitarPrestamo(Context ctx) {
        BibliotecaAuthHelper.exigirSesion(ctx);

        String correo = ctx.sessionAttribute("usuarioCorreo");
        Lector lector = lectorService.buscarPorCorreo(correo)
                .orElseThrow(() -> new DatosInvalidosException("usuario", "El usuario actual no está registrado como lector."));

        Long ejemplarId = BibliotecaAuthHelper.parsearLongObligatorio(ctx.formParam("ejemplarId"), "ejemplarId");
        prestamoService.solicitarPrestamo(lector.getId(), ejemplarId, LocalDate.now());
        ctx.redirect("/biblioteca?success=prestamo");
    }

    public void registrarDevolucion(Context ctx) {
        BibliotecaAuthHelper.exigirRolBibliotecario(ctx);

        String codigoInventario = ctx.formParam("codigoInventario");
        if (codigoInventario == null || codigoInventario.isBlank()) {
            throw new DatosInvalidosException("codigoInventario", "Debe ingresar el código de inventario.");
        }
        boolean danado = "true".equalsIgnoreCase(ctx.formParam("danado"));
        String correo = ctx.sessionAttribute("usuarioCorreo");
        Long bibliotecarioId = prestamoService.buscarBibliotecarioPorCorreo(correo)
                .map(Bibliotecario::getId)
                .orElse(null);

        prestamoService.registrarDevolucion(codigoInventario.trim(), LocalDate.now(), danado, bibliotecarioId);
        ctx.redirect("/biblioteca?success=devolucion");
    }

    public void registrarPagoMulta(Context ctx) {
        BibliotecaAuthHelper.exigirRolBibliotecario(ctx);

        Long multaId = BibliotecaAuthHelper.parsearLongObligatorio(ctx.formParam("multaId"), "multaId");
        multaService.registrarPagoMulta(multaId, LocalDate.now());

        String rutRetorno = ctx.formParam("rutRetorno");
        if (rutRetorno != null && !rutRetorno.isBlank()) {
            ctx.redirect("/biblioteca/lectores/estado?rut="
                    + java.net.URLEncoder.encode(rutRetorno.trim(), java.nio.charset.StandardCharsets.UTF_8)
                    + "&success=pago");
            return;
        }
        ctx.redirect("/biblioteca?success=pago");
    }

    public void manejarReglaNegocio(ReglaNegocioException e, Context ctx) {
        responderError(ctx, 409, "Operación rechazada", "Regla de negocio: " + e.getCodigoRegla(),
                e.getMessage(), "[" + e.getCodigoRegla() + "] " + e.getMessage());
    }

    public void manejarDatosInvalidos(DatosInvalidosException e, Context ctx) {
        responderError(ctx, 400, "Datos inválidos", "Campo inválido: " + e.getCampo(),
                e.getMessage(), "Error en campo [" + e.getCampo() + "]: " + e.getMessage());
    }

    public void manejarAccesoDenegado(AccesoDenegadoException e, Context ctx) {
        String titulo = e.getStatusCode() == 401 ? "Sesión requerida" : "Acceso denegado";
        responderError(ctx, e.getStatusCode(), titulo, null, e.getMessage(), e.getMessage());
    }

    /**
     * Red de seguridad para errores de la base de datos (RNF-06): traduce restricciones
     * conocidas a mensajes de negocio y nunca expone detalles internos al usuario.
     */
    public void manejarErrorPersistencia(PersistenceException e, Context ctx) {
        String causa = mensajesEncadenados(e);
        if (causa.contains("ux_prestamo_activo")) {
            manejarReglaNegocio(new ReglaNegocioException("RN-01", "El ejemplar acaba de ser prestado a otro lector."), ctx);
        } else if (causa.contains("multas_prestamo_id_key")) {
            manejarReglaNegocio(new ReglaNegocioException("RN-01", "El préstamo ya fue devuelto."), ctx);
        } else if (causa.contains("duplicate key")) {
            manejarReglaNegocio(new ReglaNegocioException("RN-10", "El registro ya existe."), ctx);
        } else if (causa.contains("value too long")) {
            manejarDatosInvalidos(new DatosInvalidosException("formulario", "Uno de los campos supera el largo permitido."), ctx);
        } else {
            responderError(ctx, 500, "Error interno", null,
                    "Ocurrió un error inesperado. Intente nuevamente.", "Error interno del servidor.");
        }
    }

    private static String mensajesEncadenados(Throwable t) {
        StringBuilder sb = new StringBuilder();
        for (Throwable c = t; c != null; c = c.getCause()) {
            sb.append(c.getMessage()).append(' ');
        }
        return sb.toString();
    }

    private Map<String, Object> construirModeloBase(Context ctx, List<Libro> libros, String q) {
        Map<String, Object> model = new HashMap<>();
        model.put("title", "Módulo de Biblioteca - SIGU-UCN");
        model.put("usuarioNombre", ctx.sessionAttribute("usuarioNombre"));
        model.put("usuarioRol", ctx.sessionAttribute("usuarioRol"));
        model.put("esBibliotecario", BibliotecaAuthHelper.esBibliotecario(ctx));
        model.put("libros", libros);
        model.put("busqueda", q != null ? q : "");
        model.put("mensajeExito", obtenerMensajeExito(ctx.queryParam("success")));
        return model;
    }

    private void cargarDatosActorEnModelo(Context ctx, Map<String, Object> model) {
        if (BibliotecaAuthHelper.esBibliotecario(ctx)) {
            model.put("categorias", catalogoService.listarCategorias());
            model.put("autores", catalogoService.listarAutores());
            model.put("lectoresRegistrados", lectorService.listarTodos());
            return;
        }
        String correo = ctx.sessionAttribute("usuarioCorreo");
        if (correo != null) {
            lectorService.buscarPorCorreo(correo).ifPresent(lector -> {
                EstadoLectorDTO estado = multaService.consultarEstadoLector(lector.getId());
                model.put("lector", estado.getLector());
                model.put("prestamosActivos", estado.getPrestamosActivos());
                model.put("multasPendientes", estado.getMultasPendientes());
                model.put("totalAdeudado", estado.getTotalAdeudado());
                model.put("hoy", LocalDate.now());
            });
        }
    }

    private Long resolverLectorIdParaHistorial(Context ctx, boolean esBiblio, String rutFiltro) {
        if (!esBiblio) {
            String correo = ctx.sessionAttribute("usuarioCorreo");
            return lectorService.buscarPorCorreo(correo).map(Lector::getId).orElse(-1L);
        }
        if (rutFiltro == null || rutFiltro.isBlank()) {
            return null;
        }
        Optional<Lector> lector = lectorService.buscarPorRut(rutFiltro);
        return lector.map(Lector::getId).orElse(-1L);
    }

    private String obtenerMensajeExito(String clave) {
        return clave == null ? null : MENSAJES_EXITO.get(clave);
    }

    private void responderError(Context ctx, int status, String titulo, String detalle,
                                String mensaje, String textoPlano) {
        ctx.status(status);
        if (!BibliotecaAuthHelper.aceptaHtml(ctx)) {
            ctx.result(textoPlano);
            return;
        }
        Map<String, Object> model = new HashMap<>();
        model.put("title", titulo + " - SIGU-UCN");
        model.put("usuarioNombre", ctx.sessionAttribute("usuarioNombre"));
        model.put("status", status);
        model.put("titulo", titulo);
        model.put("detalle", detalle);
        model.put("mensaje", mensaje);
        ctx.render("biblioteca/error.jte", model);
    }

    private TipoLector parsearTipoLector(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new DatosInvalidosException("tipo", "El tipo de lector es obligatorio.");
        }
        try {
            return TipoLector.valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new DatosInvalidosException("tipo", "Tipo de lector inválido.");
        }
    }

    private EstadoPrestamo parsearEstadoOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return EstadoPrestamo.valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new DatosInvalidosException("estado", "Estado de préstamo inválido.");
        }
    }

    private LocalDate parsearFechaOpcional(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(valor.trim());
        } catch (DateTimeParseException e) {
            throw new DatosInvalidosException(campo, "Formato de fecha inválido (esperado YYYY-MM-DD).");
        }
    }
}
