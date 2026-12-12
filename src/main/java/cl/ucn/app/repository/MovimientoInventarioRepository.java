package cl.ucn.app.repository;

import cl.ucn.app.model.MovimientoInventario;
import cl.ucn.app.model.TipoMovimiento;

import java.util.List;

/**
 *Acceso a los movimiento de inventario 
 */

 public interface MovimientoInventarioRepository{
    /**
     * Aplica una entrada o salida al stock del insumo y registra el movimiento,
     * ambos en una sola transancción. Si se viola una regla de negocio
     * (por ejemplo, stock insuficiente), no se guarda nada
     */

    MovimientoInventario registrar(Long insumoId, Long usuarioId, TipoMovimiento tipo, int cantidad);

    /**
     * Historial del más reciente al más antiguo. Si el tipo es null, se listan todos.
     */
    List<MovimientoInventario> listar(TipoMovimiento tipo);
 }