package cl.ucn.app.model;

import cl.ucn.app.exception.ReglaNegocioException;
import cl.ucn.app.exception.StockInsuficienteException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;



/**
 * Reglas de negocio que protege la propia entidad Insumo (CU02 / BL03 / BL07)
 */

class InsumoTest {

    private Insumo insumo;

    @BeforeEach
    void setUp() {
        insumo = new Insumo("INS-010", "Pipeta Pasteur", null,
            new Categoria("Material de vidrio"), null, 5);
    }

    @Test
    @DisplayName("Entradas y salidas actualizan el stock")
    void entradasYSalidas() {
        insumo.registrarStockInicial(8);
        insumo.registrarEntrada(12);
        insumo.registrarSalida(15);

        assertEquals(5, insumo.getStockActual());
        assertTrue(insumo.tieneStockBajo(), "5 <= minimo 5 debe alertar");
    }

    @Test 
    @DisplayName("A1: una salida mayor al stock se rechaza y el stock no cambia")
    void salidaMayorAlStock() {
        insumo.registrarStockInicial(3);

        assertThrows(StockInsuficienteException.class,
            () -> insumo.registrarSalida(99));
        assertEquals(3, insumo.getStockActual());
    }

    @Test 
    @DisplayName("A4: el stock inicial se registra una sola vez")
    void stockInicialUnaVez() {
        insumo.registrarStockInicial(8);

        assertThrows(ReglaNegocioException.class, () ->
        insumo.registrarStockInicial(5));
        assertEquals(8, insumo.getStockActual());
    }

    @Test
    @DisplayName("BL07: el stock minimo no puede ser negativo")
    void stockMinimoNegativo() {
        assertThrows(ReglaNegocioException.class, 
            () -> insumo.setStockMinimo(-1));
        assertEquals(5, insumo.getStockMinimo());
    }
}