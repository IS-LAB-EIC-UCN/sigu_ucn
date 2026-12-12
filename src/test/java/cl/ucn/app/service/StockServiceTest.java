package cl.ucn.app.service;

import cl.ucn.app.exception.ReglaNegocioException;
import cl.ucn.app.model.MovimientoInventario;
import cl.ucn.app.model.TipoMovimiento;
import cl.ucn.app.repository.MovimientoInventarioRepository;
import cl.ucn.app.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Pruebas uniarias del CU02 Gestionar stock y Cu07 Movmientos
 */

@ExtendWith(MockitoExtension.class)
class StockServiceTest {

    @Mock 
    private ProductoRepository productoRepository;
    @Mock
    private MovimientoInventarioRepository movimientoRepository;

    private StockService service;

    @BeforeEach
    void setUp() {
        service = new StockService(productoRepository, movimientoRepository);
    }

    @Test
    @DisplayName("Una salida valida se registra como movimiento SALIDA con su responsable")
    void registrarSalida() {
        MovimientoInventario esperado = new MovimientoInventario();
        when(movimientoRepository.registrar(5L, 1L, TipoMovimiento.SALIDA,
            3)).thenReturn(esperado);
        MovimientoInventario m = service.registrarSalida(5L, 1L, 3);

        assertSame(esperado, m);
        verify(movimientoRepository).registrar(5L, 1L, TipoMovimiento.SALIDA, 3);
    }

    @Test
    @DisplayName("A2: rechza cantidades vacías, cero o negativas sin tocar el stock")
    void rechazaCantidadInvalida() {
        assertThrows(ReglaNegocioException.class, () -> 
        service.registrarEntrada(5L, 1L, null));
        assertThrows(ReglaNegocioException.class, () -> 
        service.registrarEntrada(5L, 1L, 0));
        assertThrows(ReglaNegocioException.class, () -> 
        service.registrarSalida(5L, 1L, -4));
        verifyNoInteractions(movimientoRepository);
    }

    @Test
    @DisplayName("Rechaza cantidades sobre el máximo permitido")
    void rechazaCantidadExcesiva() {
        assertThrows(ReglaNegocioException.class, 
            () -> service.registrarEntrada(5L, 1L, 
                StockService.CANTIDAD_MAXIMA + 1));
        verifyNoInteractions(movimientoRepository);
    }

    @Test
    @DisplayName("Todo movimiento necesita un usuario responsable")
    void rechazaSinUsuario() {
        assertThrows(ReglaNegocioException.class,
            () -> service.registrarSalida(5L, null, 2));
        verifyNoInteractions(movimientoRepository);
    }

    @Test
    @DisplayName("Rechaza un stock inicial negativo")
    void rechazaStockInicialNegativo() {
        assertThrows(ReglaNegocioException.class,
            () -> service.registrarStockInicial(5L, -1));
        verify(productoRepository, never()).registrarStockInicial(anyLong(), anyInt());
    }

    @Test
    @DisplayName("CU07 el hisotiral filtra por tipo de movimiento")
    void historialPorTipo() {
        when(movimientoRepository.listar(TipoMovimiento.ENTRADA)).thenReturn(List.of());
        assertTrue(service.historial(TipoMovimiento.ENTRADA).isEmpty());
        verify(movimientoRepository).listar(TipoMovimiento.ENTRADA);
    }
}