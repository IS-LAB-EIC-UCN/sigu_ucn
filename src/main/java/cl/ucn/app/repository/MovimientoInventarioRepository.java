package cl.ucn.app.repository;

import cl.ucn.app.model.MovimientoInventario;
import cl.ucn.app.model.TipoMovimiento;

import java.util.List;
import java.time.LocalDateTime;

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

    /**Historial con filtros opcionales por insumo, tipo y rango de fechas en UTC.
     * Un filtro en null no se aplica; desde es inclusivo y hasta es exclusivo.
     */
   List<MovimientoInventario> listar(Long insumoId, TipoMovimiento tipo, LocalDateTime desde, 
      LocalDateTime hasta);
 }