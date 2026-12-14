package cl.ucn.app.service.reglas;

import cl.ucn.app.model.Espacio;
import cl.ucn.app.service.ReservaException;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * RN-07: solo se pueden reservar salas habilitadas.
 */
public class ReglaSalaHabilitada implements ReglaReserva {

    @Override
    public void validar(LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, Long espacioId, Espacio espacio) {
        if (espacio == null || !Boolean.TRUE.equals(espacio.getDisponible())) {
            throw new ReservaException("La sala no está disponible.");
        }
    }
}
