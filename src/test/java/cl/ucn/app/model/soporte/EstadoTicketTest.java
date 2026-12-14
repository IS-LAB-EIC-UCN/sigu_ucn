package cl.ucn.app.model.soporte;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EstadoTicketTest {

    @Test
    void admiteAsignacion_soloCreadoYAsignado() {
        assertTrue(EstadoTicket.CREADO.admiteAsignacion());
        assertTrue(EstadoTicket.ASIGNADO.admiteAsignacion());
        assertFalse(EstadoTicket.EN_RESOLUCION.admiteAsignacion());
        assertFalse(EstadoTicket.CERRADO.admiteAsignacion());
    }

    @Test
    void esFinal_soloCerrado() {
        assertFalse(EstadoTicket.CREADO.esFinal());
        assertFalse(EstadoTicket.ASIGNADO.esFinal());
        assertFalse(EstadoTicket.EN_RESOLUCION.esFinal());
        assertTrue(EstadoTicket.CERRADO.esFinal());
    }
}
