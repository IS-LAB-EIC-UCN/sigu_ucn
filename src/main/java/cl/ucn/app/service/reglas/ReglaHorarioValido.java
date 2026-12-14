package cl.ucn.app.service.reglas;

import cl.ucn.app.model.Espacio;
import cl.ucn.app.service.ReservaException;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * La hora de término tiene que ser posterior a la de inicio.
 */
public class ReglaHorarioValido implements ReglaReserva {

    @Override
    public void validar(LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, Long espacioId, Espacio espacio) {
        if (horaInicio == null || horaFin == null) {
            throw new ReservaException("Faltan datos obligatorios para crear la reserva.");
        }

        if (!horaFin.isAfter(horaInicio)) {
            throw new ReservaException("La hora de término debe ser posterior a la hora de inicio.");
        }
    }
}
