package cl.ucn.app.integracion;

import cl.ucn.app.repository.JpaEspacioRepository;
import cl.ucn.app.repository.JpaReservaRepository;
import cl.ucn.app.repository.JpaUsuarioRepository;
import cl.ucn.app.model.Espacio;
import cl.ucn.app.model.Reserva;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.repository.EspacioRepository;
import cl.ucn.app.repository.ReservaRepository;
import cl.ucn.app.repository.UsuarioRepository;
import cl.ucn.app.service.ReservaException;
import cl.ucn.app.service.ReservaService;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integración 2 – Flujo crítico (RN-01, RF-10, RNF-04, RN-05): una sala no puede tener
 * dos reservas activas solapadas. Se verifica en el servicio y en la propia base de datos
 * (restricción excl_reservas_sin_solape), que protege incluso ante solicitudes simultáneas.
 */
@DisplayName("Integración: impedir reservas en conflicto de horario")
class ConflictoHorarioIntegracionTest extends IntegracionPostgresBase {

    private final ReservaRepository reservaRepository = new JpaReservaRepository();
    private final UsuarioRepository usuarioRepository = new JpaUsuarioRepository();
    private final EspacioRepository espacioRepository = new JpaEspacioRepository();
    private final ReservaService servicio = new ReservaService(
            reservaRepository, Clock.systemDefaultZone(), usuarioRepository, espacioRepository);

    @Test
    @DisplayName("El servicio rechaza una reserva que se solapa con otra activa")
    void elServicioRechazaUnaReservaSolapada() throws Exception {
        servicio.crearReserva(estudianteId, salaId, fecha, LocalTime.of(10, 0), LocalTime.of(11, 0), "Primera");

        ReservaException error = assertThrows(ReservaException.class, () -> servicio.crearReserva(
                docenteId, salaId, fecha, LocalTime.of(10, 30), LocalTime.of(11, 30), "Segunda"));

        assertTrue(error.getMessage().contains("ya tiene una reserva"));
        assertEquals(1, contar("SELECT COUNT(*) FROM reservas WHERE espacio_id = ?", salaId));
    }

    @Test
    @DisplayName("La base de datos rechaza el solape aunque se omita la verificación del servicio")
    void laBaseDeDatosRechazaElSolapeSinPasarPorElServicio() throws Exception {
        servicio.crearReserva(estudianteId, salaId, fecha, LocalTime.of(10, 0), LocalTime.of(11, 0), "Primera");

        // Simula la carrera: se guarda directo en el repositorio, sin existeConflicto()
        Usuario docente = usuarioRepository.findById(docenteId);
        Espacio sala = espacioRepository.findById(salaId);
        Reserva solapada = new Reserva(fecha, LocalTime.of(10, 30), LocalTime.of(11, 30), "Carrera", docente, sala);

        PersistenceException error = assertThrows(PersistenceException.class, () -> reservaRepository.guardar(solapada));

        assertTrue(cadenaDeCausasContiene(error, "excl_reservas_sin_solape"),
                "El rechazo debe venir de la restricción de exclusión de PostgreSQL");
        assertEquals(1, contar("SELECT COUNT(*) FROM reservas WHERE espacio_id = ?", salaId));
    }

    @Test
    @DisplayName("Se permiten reservas contiguas y sobre un bloque cancelado o rechazado")
    void sePermitenReservasContiguasYSobreBloquesNoActivos() throws Exception {
        servicio.crearReserva(estudianteId, salaId, fecha, LocalTime.of(10, 0), LocalTime.of(11, 0), "Base");
        insertarReserva("CANCELADA", fecha, LocalTime.of(14, 0), LocalTime.of(15, 0), estudianteId, null);
        insertarReserva("RECHAZADA", fecha, LocalTime.of(16, 0), LocalTime.of(17, 0), estudianteId, "Sin cupo");

        // Rango semiabierto [inicio, fin): 11:00 puede comenzar justo cuando termina la anterior
        assertDoesNotThrow(() -> servicio.crearReserva(docenteId, salaId, fecha,
                LocalTime.of(11, 0), LocalTime.of(12, 0), "Contigua"));
        // Las reservas CANCELADA y RECHAZADA no ocupan el bloque (RN-05)
        assertDoesNotThrow(() -> servicio.crearReserva(docenteId, salaId, fecha,
                LocalTime.of(14, 0), LocalTime.of(15, 0), "Sobre cancelada"));
        assertDoesNotThrow(() -> servicio.crearReserva(docenteId, salaId, fecha,
                LocalTime.of(16, 0), LocalTime.of(17, 0), "Sobre rechazada"));

        // La reserva base más las tres nuevas quedan activas (PENDIENTE)
        assertEquals(4, contar("SELECT COUNT(*) FROM reservas WHERE espacio_id = ? AND estado = 'PENDIENTE'", salaId));
    }

    private static boolean cadenaDeCausasContiene(Throwable error, String texto) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t.getMessage() != null && t.getMessage().contains(texto)) {
                return true;
            }
        }
        return false;
    }
}
