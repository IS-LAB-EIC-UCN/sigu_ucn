package cl.ucn.app.integracion;

import cl.ucn.app.repository.JpaEspacioRepository;
import cl.ucn.app.repository.JpaReservaRepository;
import cl.ucn.app.repository.JpaUsuarioRepository;
import cl.ucn.app.model.EstadoReserva;
import cl.ucn.app.model.Reserva;
import cl.ucn.app.repository.EspacioRepository;
import cl.ucn.app.repository.ReservaRepository;
import cl.ucn.app.repository.UsuarioRepository;
import cl.ucn.app.service.ReservaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Integración 1 – Persistencia (RF-05): crear una reserva atraviesa servicio, repositorio
 * JPA y PostgreSQL, y queda guardada con su estado, fecha de creación y relaciones.
 */
@DisplayName("Integración: crear reserva y persistirla en PostgreSQL")
class CrearReservaIntegracionTest extends IntegracionPostgresBase {

    private final ReservaRepository reservaRepository = new JpaReservaRepository();
    private final ReservaService servicio = new ReservaService(
            reservaRepository, Clock.systemDefaultZone(), new JpaUsuarioRepository(), new JpaEspacioRepository());

    @Test
    @DisplayName("La reserva se guarda PENDIENTE, con fecha de creación y asociada al usuario y la sala")
    void crearReservaLaPersisteComoPendienteConSusRelaciones() throws Exception {
        Reserva creada = servicio.crearReserva(estudianteId, salaId, fecha,
                LocalTime.of(10, 0), LocalTime.of(11, 0), "  Estudio grupal  ");

        assertNotNull(creada.getId(), "La base debe asignar un id");

        // Se relee con una consulta nueva, no se usa el objeto en memoria
        Reserva leida = reservaRepository.buscarPorId(creada.getId());
        assertEquals(EstadoReserva.PENDIENTE, leida.getEstado());
        assertEquals("Estudio grupal", leida.getMotivo(), "El motivo se guarda sin espacios extra");
        assertEquals(CORREO_ESTUDIANTE, leida.getUsuario().getCorreo());
        assertEquals(salaId, leida.getEspacio().getId());
        assertEquals(fecha, leida.getFechaReserva());
        assertNotNull(leida.getFechaCreacion(), "fecha_creacion se asigna al persistir");

        // El enum se guarda como texto en la columna (EnumType.STRING), compatible con el CHECK de la tabla
        assertEquals("PENDIENTE", consultarTexto("SELECT estado FROM reservas WHERE id = ?", creada.getId()));
    }
}
