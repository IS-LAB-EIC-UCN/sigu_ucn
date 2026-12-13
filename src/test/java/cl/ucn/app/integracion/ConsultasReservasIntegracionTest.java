package cl.ucn.app.integracion;

import cl.ucn.app.repository.JpaEspacioRepository;
import cl.ucn.app.repository.JpaReservaRepository;
import cl.ucn.app.model.BloqueHorario;
import cl.ucn.app.model.EstadoReserva;
import cl.ucn.app.model.Reserva;
import cl.ucn.app.repository.EspacioRepository;
import cl.ucn.app.repository.ReservaRepository;
import cl.ucn.app.service.Disponibilidad;
import cl.ucn.app.service.DisponibilidadService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integración 3 – Consultas relevantes (RF-04, RF-08, RF-09, RN-06): las consultas JPQL
 * contra PostgreSQL filtran, ordenan y respetan la visibilidad por usuario.
 */
@DisplayName("Integración: historial con filtros y disponibilidad de sala")
class ConsultasReservasIntegracionTest extends IntegracionPostgresBase {

    private final ReservaRepository reservaRepository = new JpaReservaRepository();

    @Test
    @DisplayName("El historial filtra por sala, fecha y estado, ordena descendente y solo muestra las propias")
    void elHistorialFiltraOrdenaYRespetaLaVisibilidad() throws Exception {
        Long antigua = insertarReserva("PENDIENTE", fecha, LocalTime.of(9, 0), LocalTime.of(10, 0), estudianteId, null);
        Long tarde = insertarReserva("APROBADA", fecha, LocalTime.of(15, 0), LocalTime.of(16, 0), estudianteId, null);
        Long otroDia = insertarReserva("CANCELADA", fecha.plusDays(1), LocalTime.of(9, 0), LocalTime.of(10, 0), estudianteId, null);
        insertarReserva("PENDIENTE", fecha, LocalTime.of(11, 0), LocalTime.of(12, 0), docenteId, null);

        // Solo las del estudiante (RN-06), de la más reciente a la más antigua (RF-08)
        List<Reserva> todas = reservaRepository.buscarPorUsuario(estudianteId, salaId, null, null);
        assertEquals(List.of(otroDia, tarde, antigua), ids(todas));

        // Filtros individuales y combinados (RF-09)
        assertEquals(List.of(tarde), ids(reservaRepository.buscarPorUsuario(estudianteId, salaId, null, "APROBADA")));
        assertEquals(List.of(tarde, antigua), ids(reservaRepository.buscarPorUsuario(estudianteId, salaId, fecha, null)));
        assertEquals(List.of(antigua), ids(reservaRepository.buscarPorUsuario(estudianteId, salaId, fecha, "PENDIENTE")));
        assertTrue(reservaRepository.buscarPorUsuario(estudianteId, salaId, fecha.plusDays(1), "APROBADA").isEmpty());
    }

    @Test
    @DisplayName("La disponibilidad solo marca como ocupados los bloques de reservas activas")
    void laDisponibilidadSoloConsideraReservasActivas() throws Exception {
        insertarReserva("PENDIENTE", fecha, LocalTime.of(9, 0), LocalTime.of(10, 0), estudianteId, null);
        insertarReserva("APROBADA", fecha, LocalTime.of(12, 0), LocalTime.of(13, 0), docenteId, null);
        insertarReserva("CANCELADA", fecha, LocalTime.of(14, 0), LocalTime.of(15, 0), estudianteId, null);
        insertarReserva("RECHAZADA", fecha, LocalTime.of(16, 0), LocalTime.of(17, 0), estudianteId, "Sin cupo");

        Disponibilidad disponibilidad = new DisponibilidadService(reservaRepository, new JpaEspacioRepository())
                .consultar(salaId, fecha);

        List<BloqueHorario> ocupados = disponibilidad.ocupados();
        assertEquals(2, ocupados.size(), "CANCELADA y RECHAZADA no ocupan el bloque");
        assertEquals(new BloqueHorario(LocalTime.of(9, 0), LocalTime.of(10, 0), EstadoReserva.PENDIENTE), ocupados.get(0));
        assertEquals(new BloqueHorario(LocalTime.of(12, 0), LocalTime.of(13, 0), EstadoReserva.APROBADA), ocupados.get(1));
        assertTrue(disponibilidad.libres().stream()
                        .anyMatch(b -> !b.inicio().isAfter(LocalTime.of(14, 0)) && !b.fin().isBefore(LocalTime.of(15, 0))),
                "El bloque de la reserva cancelada debe aparecer libre");
    }

    private static List<Long> ids(List<Reserva> reservas) {
        return reservas.stream().map(Reserva::getId).toList();
    }
}
