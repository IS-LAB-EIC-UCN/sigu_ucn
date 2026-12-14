package cl.ucn.app.service.reglas;

import cl.ucn.app.model.Espacio;
import cl.ucn.app.repository.ReservaRepository;
import cl.ucn.app.service.ReservaException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

/**
 * RN-01: la sala no puede tener otra reserva activa que se cruce con el horario pedido.
 *
 * Si dos solicitudes llegan al mismo tiempo, la restricción excl_reservas_sin_solape
 * de la base de datos rechaza la segunda (ver ReservaService.crearReserva).
 */
public class ReglaSinConflicto implements ReglaReserva {

    /** Se usa también en ReservaService, para que ambos casos muestren el mismo mensaje. */
    public static final String MENSAJE_CONFLICTO =
            "La sala ya tiene una reserva en el horario solicitado. Elija otro horario u otra sala.";

    private final ReservaRepository reservaRepository;

    public ReglaSinConflicto(ReservaRepository reservaRepository) {
        this.reservaRepository = Objects.requireNonNull(reservaRepository);
    }

    @Override
    public void validar(LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, Long espacioId, Espacio espacio) {
        if (reservaRepository.existeConflicto(espacioId, fecha, horaInicio, horaFin)) {
            throw new ReservaException(MENSAJE_CONFLICTO);
        }
    }
}
