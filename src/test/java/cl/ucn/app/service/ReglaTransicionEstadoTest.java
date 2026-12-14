package cl.ucn.app.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReglaTransicionEstadoTest {

    @Test
    void baristaSoloPreparaHastaListoYNoEntrega() {
        ReglaTransicionEstado regla = new TransicionBarista();

        assertEquals("EN_PREPARACION", regla.siguienteEstadoPermitido("PENDIENTE"));
        assertEquals("LISTO", regla.siguienteEstadoPermitido("EN_PREPARACION"));
        assertNull(regla.siguienteEstadoPermitido("LISTO"));
        assertNull(regla.siguienteEstadoPermitido("ENTREGADO"));
        assertNull(regla.siguienteEstadoPermitido("ANULADO"));
    }

    @Test
    void cajeroSoloEntregaPedidosListosYNoPrepara() {
        ReglaTransicionEstado regla = new TransicionCajero();

        assertNull(regla.siguienteEstadoPermitido("PENDIENTE"));
        assertNull(regla.siguienteEstadoPermitido("EN_PREPARACION"));
        assertEquals("ENTREGADO", regla.siguienteEstadoPermitido("LISTO"));
        assertNull(regla.siguienteEstadoPermitido("ENTREGADO"));
        assertNull(regla.siguienteEstadoPermitido("ANULADO"));
    }

    @Test
    void adminPuedeAvanzarTodoElFlujoValidoPeroNoEstadosFinales() {
        ReglaTransicionEstado regla = new TransicionAdmin();

        assertEquals("EN_PREPARACION", regla.siguienteEstadoPermitido("PENDIENTE"));
        assertEquals("LISTO", regla.siguienteEstadoPermitido("EN_PREPARACION"));
        assertEquals("ENTREGADO", regla.siguienteEstadoPermitido("LISTO"));
        assertNull(regla.siguienteEstadoPermitido("ENTREGADO"));
        assertNull(regla.siguienteEstadoPermitido("ANULADO"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"PENDIENTE", "EN_PREPARACION", "LISTO", "ENTREGADO", "ANULADO"})
    void todasLasReglasCumplenContratoDeSustitucion(String estado) {
        List<ReglaTransicionEstado> reglas = List.of(
                new TransicionBarista(),
                new TransicionCajero(),
                new TransicionAdmin()
        );

        for (ReglaTransicionEstado regla : reglas) {
            boolean esperado = regla.siguienteEstadoPermitido(estado) != null;
            assertEquals(esperado, regla.puedeAvanzar(estado));
        }
    }
}
