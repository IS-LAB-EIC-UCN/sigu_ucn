package cl.ucn.app.service.reglas;

import cl.ucn.app.model.Espacio;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Regla que debe cumplir una solicitud antes de crear la reserva (RNF-09).
 *
 * Cada regla es una clase independiente: para agregar una validación nueva basta con
 * crear otra implementación y sumarla en {@link ReglasReservaFactory}, sin modificar
 * ReservaService.
 */
public interface ReglaReserva {

    /**
     * Revisa la solicitud y lanza ReservaException con el motivo si no se cumple.
     */
    void validar(LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, Long espacioId, Espacio espacio);
}
