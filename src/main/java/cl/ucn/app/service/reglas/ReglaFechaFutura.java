package cl.ucn.app.service.reglas;

import cl.ucn.app.model.Espacio;
import cl.ucn.app.service.ReservaException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;

/**
 * RN-04: no se puede reservar en una fecha y hora que ya pasaron.
 * Recibe un Clock para poder probar la regla con una fecha fija.
 */
public class ReglaFechaFutura implements ReglaReserva {

    private final Clock reloj;

    public ReglaFechaFutura(Clock reloj) {
        this.reloj = Objects.requireNonNull(reloj);
    }

    @Override
    public void validar(LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, Long espacioId, Espacio espacio) {
        if (fecha == null || horaInicio == null) {
            throw new ReservaException("Faltan datos obligatorios para crear la reserva.");
        }

        LocalDateTime inicio = LocalDateTime.of(fecha, horaInicio);
        if (!inicio.isAfter(LocalDateTime.now(reloj))) {
            throw new ReservaException("La reserva debe comenzar en una fecha y hora futura.");
        }
    }
}
