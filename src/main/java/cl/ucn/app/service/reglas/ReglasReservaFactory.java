package cl.ucn.app.service.reglas;

import cl.ucn.app.repository.ReservaRepository;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

/**
 * Arma la lista de reglas que se revisan al crear una reserva, en el orden en que se aplican.
 * Para agregar una regla nueva solo hay que sumarla aquí; ReservaService no cambia.
 */
public final class ReglasReservaFactory {

    private ReglasReservaFactory() {
    }

    public static List<ReglaReserva> crear(Clock reloj, ReservaRepository reservaRepository) {
        Objects.requireNonNull(reloj);
        Objects.requireNonNull(reservaRepository);

        return List.of(
                new ReglaFechaFutura(reloj),
                new ReglaHorarioValido(),
                new ReglaSalaHabilitada(),
                new ReglaSinConflicto(reservaRepository)
        );
    }
}
