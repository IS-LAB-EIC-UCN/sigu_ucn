package cl.ucn.app.controller;

import cl.ucn.app.model.Insumo;
import cl.ucn.app.model.MovimientoInventario;
import cl.ucn.app.model.TipoMovimiento;
import cl.ucn.app.service.InventarioService;
import cl.ucn.app.service.StockService;
import cl.ucn.app.util.RolesInventario;
import io.javalin.http.Context;

import java.util.HashMap;
import java.util.Map;

/**
 * CU02 Gestionar stokc y cu07 Movimientos de inventario
*/

public class StockController extends InventarioControllerBase {

    private static final String VISTA_STOCK = "/inventario/stock";

    private final StockService stockService;
    private final InventarioService inventarioService;

    public StockController(StockService stockService, InventarioService inventarioService) {
        this.stockService = stockService;
        this.inventarioService = inventarioService;
    }

    /**GET /inventario/stock */
    public void vista(Context ctx) {
        Map<String, Object> datos = new HashMap<>();
        datos.put("insumos", stockService.listarInsumos());
        datos.put("esAdmin", RolesInventario.esAdmin(rol(ctx)));
        render(ctx, "stock.jte", "Gestionar stock", datos);
    }
    /**POST /inventario/stock/{id}/inicial */
    public void registrarStockInicial(Context ctx) {
        ejecutarYRedirigir(ctx, VISTA_STOCK, () -> {
            Insumo insumo = stockService.registrarStockInicial(
                idDeRuta(ctx), enteroOpcional(ctx.formParam("cantidad")));
            return "Stock inicial de " + insumo.getCodigo() + " registrado: "
                    + insumo.getStockActual() + " unidades." + avisoStockBajo(insumo);
        });
    }

    /**POST /inventario/stock/{id}/entrada */
    public void registrarEntrada(Context ctx) {
        ejecutarYRedirigir(ctx, VISTA_STOCK, () -> {
            MovimientoInventario m = stockService.registrarEntrada(
                idDeRuta(ctx), usuarioId(ctx),
                enteroOpcional(ctx.formParam("cantidad")));
                return mensajeMovimiento(m);
        });
    }
    /**POST /inventario/stock/{id}/salida */
    public void registrarSalida(Context ctx) {
        ejecutarYRedirigir(ctx, VISTA_STOCK, () -> {
            MovimientoInventario m = stockService.registrarSalida(
                idDeRuta(ctx), usuarioId(ctx),
                enteroOpcional(ctx.formParam("cantidad")));
            return mensajeMovimiento(m);
        });
    }
    /**POST /inventario/stock/{id}/minimo (solo administrador)*/
    public void definirStockMinimo(Context ctx) {
        ejecutarYRedirigir(ctx, VISTA_STOCK, () -> {
            Insumo insumo = inventarioService.definirStockMinimo(
                idDeRuta(ctx), enteroOpcional(ctx.formParam("stockMinimo")));
            return "Stok mínimo de " + insumo.getCodigo() + " actualizado a "
                    + insumo.getStockMinimo() + "." + avisoStockBajo(insumo);
        });
    }

    /** GET /inventario/movimientos?tipo=ENTRADA|SALIDA */
    public void movimientos(Context ctx) {
        TipoMovimiento tipo = parseTipo(ctx.queryParam("tipo"));
        Map<String, Object> datos = new HashMap<>();
        datos.put("movimientos", stockService.historial(tipo));
        datos.put("tipoSeleccionado", tipo == null ? "" : tipo.name());
        render(ctx, "movimientos.jte", "Movimientos de inventario", datos);
    }


    private static TipoMovimiento parseTipo(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        } 
        try {
            return TipoMovimiento.valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
    private static String mensajeMovimiento(MovimientoInventario m) {
        Insumo insumo = m.getInsumo();
        String accion = m.getTipo() == TipoMovimiento.ENTRADA ? "Entrada" : "Salida";
        return accion + " de " + m.getCantidad() + " unidades de " + insumo.getCodigo()
                + " registrada. Stock actual: " + insumo.getStockActual() +
                "." + avisoStockBajo(insumo);
    }
    private static String avisoStockBajo(Insumo insumo) {
        return insumo.tieneStockBajo() ? " Alerta: Stock bajo (minimo " + insumo.getStockMinimo() +
                ")." : "";
    }
}