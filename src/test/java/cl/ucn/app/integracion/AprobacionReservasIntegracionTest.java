package cl.ucn.app.integracion;

import cl.ucn.app.repository.JpaReservaRepository;
import cl.ucn.app.repository.ReservaRepository;
import cl.ucn.app.service.AdminReservaService;
import cl.ucn.app.service.ReservaException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integración 4 – Flujo del administrador (RF-07, RF-11, RN-03): aprobar y rechazar
 * persisten el nuevo estado, y la base de datos refuerza las reglas de estado.
 */
@DisplayName("Integración: aprobar y rechazar reservas")
class AprobacionReservasIntegracionTest extends IntegracionPostgresBase {

    private final ReservaRepository reservaRepository = new JpaReservaRepository();
    private final AdminReservaService admin = new AdminReservaService(reservaRepository);

    @Test
    @DisplayName("Aprobar y rechazar guardan el estado y el motivo, y las sacan de pendientes")
    void aprobarYRechazarPersistenElNuevoEstado() throws Exception {
        Long aAprobar = insertarReserva("PENDIENTE", fecha, LocalTime.of(9, 0), LocalTime.of(10, 0), estudianteId, null);
        Long aRechazar = insertarReserva("PENDIENTE", fecha, LocalTime.of(11, 0), LocalTime.of(12, 0), docenteId, null);
        assertTrue(idsPendientes().contains(aAprobar) && idsPendientes().contains(aRechazar));

        admin.aprobar(aAprobar);
        admin.rechazar(aRechazar, "  Sala en mantención  ");

        assertEquals("APROBADA", consultarTexto("SELECT estado FROM reservas WHERE id = ?", aAprobar));
        assertEquals("RECHAZADA", consultarTexto("SELECT estado FROM reservas WHERE id = ?", aRechazar));
        assertEquals("Sala en mantención", consultarTexto("SELECT motivo_rechazo FROM reservas WHERE id = ?", aRechazar));
        assertFalse(idsPendientes().contains(aAprobar), "Una reserva aprobada ya no está pendiente (RF-11)");
        assertFalse(idsPendientes().contains(aRechazar), "Una reserva rechazada ya no está pendiente (RF-11)");
    }

    @Test
    @DisplayName("Una reserva cancelada no puede aprobarse y la base exige motivo al rechazar")
    void lasReglasDeEstadoSeRespetanEnLaBaseDeDatos() throws Exception {
        Long cancelada = insertarReserva("CANCELADA", fecha, LocalTime.of(9, 0), LocalTime.of(10, 0), estudianteId, null);
        Long pendiente = insertarReserva("PENDIENTE", fecha, LocalTime.of(11, 0), LocalTime.of(12, 0), estudianteId, null);

        // RN-03: el servicio lo impide y el estado no cambia en la base
        assertThrows(ReservaException.class, () -> admin.aprobar(cancelada));
        assertEquals("CANCELADA", consultarTexto("SELECT estado FROM reservas WHERE id = ?", cancelada));

        // RF-07: aunque se salte el código, el CHECK de la tabla impide un rechazo sin motivo
        SQLException error = assertThrows(SQLException.class,
                () -> ejecutar("UPDATE reservas SET estado = 'RECHAZADA' WHERE id = ?", pendiente));
        assertTrue(error.getMessage().contains("chk_reservas_motivo_rechazo"));
        assertEquals("PENDIENTE", consultarTexto("SELECT estado FROM reservas WHERE id = ?", pendiente));
    }

    private java.util.List<Long> idsPendientes() {
        return reservaRepository.buscarPendientes().stream().map(r -> r.getId()).toList();
    }
}
