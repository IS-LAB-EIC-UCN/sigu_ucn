package cl.ucn.app.service;

import cl.ucn.app.exception.ReglaNegocioException;
import cl.ucn.app.model.Insumo;
import cl.ucn.app.model.MovimientoInventario;
import cl.ucn.app.model.TipoMovimiento;
import cl.ucn.app.repository.MovimientoInventarioRepository;
import cl.ucn.app.repository.ProductoRepository;
import cl.ucn.app.util.FechasInventario;
import java.time.LocalDate;

import java.util.List;

/**
 * CU02- Gestionar stock y CU07 - Movimientos de inventario.
 * reglas: el stock no puede ser negativo, toda entrada/salida queda
 * registrada y el stock inicialll se registra una sola veaz,
 */

public class StockService {
    /**Limite razonable por operacion para evitar erroress de digitacion u desbordees */
    static final int CANTIDAD_MAXIMA = 100_000;

    private final ProductoRepository productoRepository;
    private final MovimientoInventarioRepository movimientoRepository;

    public StockService(ProductoRepository productoRepository, 
        MovimientoInventarioRepository movimientoRepository) {
            this.productoRepository = productoRepository;
            this.movimientoRepository = movimientoRepository;
        }

        public List<Insumo> listarInsumos() {
            return productoRepository.listarInsumos();
        }

        public Insumo registrarStockInicial(Long insumoId, Integer cantidad) {
            if (cantidad == null || cantidad < 0 || cantidad > CANTIDAD_MAXIMA) {
                throw new ReglaNegocioException(
                    "El stock inicial debe ser un número entre 0 y " +
                    CANTIDAD_MAXIMA + ".");
            }
            return productoRepository.registrarStockInicial(insumoId, cantidad);
        }

        public MovimientoInventario registrarEntrada(Long insumoId,
            Long usuarioId, Integer cantidad) {
                return registrarMovimiento(insumoId, usuarioId, 
                    TipoMovimiento.ENTRADA, cantidad);
            }
        public MovimientoInventario registrarSalida(Long insumoId, Long usuarioId,
            Integer cantidad) {
                return registrarMovimiento(insumoId, usuarioId, TipoMovimiento.SALIDA,
                    cantidad);
            }
        public List<MovimientoInventario> historial(TipoMovimiento tipo) {
            return movimientoRepository.listar(tipo);
        }

        public List<MovimientoInventario> historial(Long insumoId, TipoMovimiento tipo,
    LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new ReglaNegocioException(
                "La fecha desde no puede ser posterior a la fecha hasta.");
        }
        return movimientoRepository.listar(insumoId, tipo,
            desde == null ? null : FechasInventario.inicioDelDiaUtc(desde),
            hasta == null ? null : FechasInventario.inicioDelDiaUtc(hasta.plusDays(1)));
        }
        
        private MovimientoInventario registrarMovimiento(Long insumoId, 
            Long usuarioId, TipoMovimiento tipo, Integer cantidad) {
                if (usuarioId == null) {
                    throw new ReglaNegocioException("Debe iniciar sesión para registrar movimientos.");
                }
                if (cantidad == null || cantidad <= 0 || cantidad > CANTIDAD_MAXIMA) {
                    throw new ReglaNegocioException(
                        "La cantidad debe ser un número entre 1 y " +
                        CANTIDAD_MAXIMA + ".");
                }
                return movimientoRepository.registrar(insumoId, usuarioId, tipo, cantidad);
            }
}