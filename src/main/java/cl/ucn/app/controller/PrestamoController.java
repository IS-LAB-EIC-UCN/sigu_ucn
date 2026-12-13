package cl.ucn.app.controller;

import cl.ucn.app.model.Prestamo;
import cl.ucn.app.service.PrestamoService;
import cl.ucn.app.exception.ReglaNegocioException;
import java.util.List;
import io.javalin.http.Context;

import java.util.HashMap;
import java.util.Map;

/**
 * CU03 - Solicitar préstamo de equipo y CU04 - Registrar devolución (Grupo 5).
 */
public class PrestamoController extends InventarioControllerBase {

    private final PrestamoService prestamoService;

    public PrestamoController(PrestamoService prestamoService) {
        this.prestamoService = prestamoService;
    }

    /**
     * GET /inventario/prestamos
     */
    public void formularioPrestamo(Context ctx) {
        Map<String, Object> datos = new HashMap<>();
        datos.put("equipos", prestamoService.equiposDisponibles());
        datos.put("misPrestamos", prestamoService.prestamosDeUsuario(usuarioId(ctx)));
        render(ctx, "prestamos.jte", "Solicitar préstamo", datos);
    }

    /**
     * POST /inventario/prestamos
     */
    public void solicitarPrestamo(Context ctx) {
        ejecutarYRedirigir(ctx, "/inventario/prestamos", () -> {
            Prestamo prestamo = prestamoService.solicitarPrestamo(
                    longOpcional(ctx.formParam("equipoId")), usuarioId(ctx));
            return "Préstamo registrado: " + prestamo.getEquipo().getCodigo()
                    + " - " + prestamo.getEquipo().getNombre() + ".";
        });
    }

    /**
     * GET /inventario/devoluciones
     */
    public void listaDevoluciones(Context ctx) {
        Map<String, Object> datos = new HashMap<>();
        datos.put("prestamos", prestamoService.prestamosActivos());
        render(ctx, "devoluciones.jte", "Registrar devolución", datos);
    }

    /**
     * GET /inventario/prestamos/historial?equipo=&usuario=
     */
    public void historial(Context ctx) {
        String equipo = textoFiltro(ctx.queryParam("equipo"));
        String usuario = textoFiltro(ctx.queryParam("usuario"));
        Map<String, Object> datos = new HashMap<>();
        datos.put("equipos", prestamoService.equiposConPrestamos());
        datos.put("usuarios", prestamoService.solicitantes());
        datos.put("equipoSeleccionado", equipo);
        datos.put("usuarioSeleccionado", usuario);
        datos.put("hayFiltros", !equipo.isEmpty() || !usuario.isEmpty());
        try {
            datos.put("prestamos", prestamoService.historial(longOpcional(equipo), longOpcional(usuario)));
        } catch (ReglaNegocioException e) {
            datos.put("prestamos", List.of());
            datos.put("errorFiltro", e.getMessage());
        }
        render(ctx, "historial-prestamos.jte", "Historial de préstamos", datos);
    }

    private static String textoFiltro(String valor) {
        return valor == null ? "" : valor.trim();
    }


    /**
     * POST /inventario/devoluciones
     */
    public void registrarDevolucion(Context ctx) {
        ejecutarYRedirigir(ctx, "/inventario/devoluciones", () -> {
            Prestamo prestamo = prestamoService.registrarDevolucion(
                    longOpcional(ctx.formParam("prestamoId")), usuarioId(ctx));
            return "Devolución registrada: " + prestamo.getEquipo().getCodigo()
                    + " - " + prestamo.getEquipo().getNombre() + " vuelve a estar disponible.";
        });
    }
}
