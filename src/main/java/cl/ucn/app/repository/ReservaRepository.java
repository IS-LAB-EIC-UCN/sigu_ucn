package cl.ucn.app.repository;

import cl.ucn.app.model.Reserva;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface ReservaRepository {

    List<Reserva> buscarPorUsuario(Long usuarioId, Long espacioId, LocalDate fecha, String estado);

    List<Reserva> buscarPendientes();

    Reserva buscarPorId(Long id);

    List<Reserva> buscarActivasPorEspacioYFecha(Long espacioId, LocalDate fecha);

    void actualizar(Reserva reserva);

    void guardar(Reserva reserva);

    boolean existeConflicto(Long espacioId, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin);
}