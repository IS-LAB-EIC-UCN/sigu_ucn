package cl.ucn.app.service;

import cl.ucn.app.model.Espacio;
import cl.ucn.app.model.Reserva;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.repository.EspacioRepository;
import cl.ucn.app.repository.ReservaRepository;
import cl.ucn.app.repository.UsuarioRepository;
import cl.ucn.app.service.reglas.ReglaReserva;
import cl.ucn.app.service.reglas.ReglaSinConflicto;
import cl.ucn.app.service.reglas.ReglasReservaFactory;
import jakarta.persistence.PersistenceException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class ReservaService {

    static final String MENSAJE_CONFLICTO = ReglaSinConflicto.MENSAJE_CONFLICTO;
    private static final String RESTRICCION_SIN_SOLAPE = "excl_reservas_sin_solape";

    private final ReservaRepository reservaRepository;
    private final Clock reloj;
    private final UsuarioRepository usuarioRepository;
    private final EspacioRepository espacioRepository;
    private final List<ReglaReserva> reglas;

    /** Usa las reglas estándar del módulo (ver ReglasReservaFactory). */
    public ReservaService(ReservaRepository reservaRepository, Clock reloj,
                          UsuarioRepository usuarioRepository, EspacioRepository espacioRepository) {
        this(reservaRepository, reloj, usuarioRepository, espacioRepository,
                ReglasReservaFactory.crear(reloj, reservaRepository));
    }

    /** Permite indicar otras reglas, por ejemplo en las pruebas o al agregar una nueva (RNF-09). */
    public ReservaService(ReservaRepository reservaRepository, Clock reloj,
                          UsuarioRepository usuarioRepository, EspacioRepository espacioRepository,
                          List<ReglaReserva> reglas) {
        this.reservaRepository = Objects.requireNonNull(reservaRepository);
        this.reloj = Objects.requireNonNull(reloj);
        this.usuarioRepository = Objects.requireNonNull(usuarioRepository);
        this.espacioRepository = Objects.requireNonNull(espacioRepository);
        this.reglas = List.copyOf(Objects.requireNonNull(reglas));
    }

    public Reserva crearReserva(Long usuarioId, Long espacioId, LocalDate fecha,
                                LocalTime horaInicio, LocalTime horaFin, String motivo) {
        if (usuarioId == null || espacioId == null || fecha == null || horaInicio == null || horaFin == null) {
            throw new ReservaException("Faltan datos obligatorios para crear la reserva.");
        }

        if (motivo == null || motivo.isBlank()) {
            throw new ReservaException("Debe indicar el motivo de la reserva.");
        }

        Usuario usuario = usuarioRepository.findById(usuarioId);
        if (usuario == null) {
            throw new ReservaException("El usuario no existe.");
        }

        Espacio espacio = espacioRepository.findById(espacioId);
        if (espacio == null) {
            throw new ReservaException("La sala solicitada no existe.");
        }

        // Fecha futura, horario válido, sala habilitada y sin conflicto: cada una es una clase aparte
        for (ReglaReserva regla : reglas) {
            regla.validar(fecha, horaInicio, horaFin, espacioId, espacio);
        }

        Reserva reserva = new Reserva(fecha, horaInicio, horaFin, motivo.trim(), usuario, espacio);

        try {
            reservaRepository.guardar(reserva);
        } catch (PersistenceException e) {
            // RNF-04: si dos solicitudes simultáneas pasan la verificación anterior,
            // la restricción excl_reservas_sin_solape de PostgreSQL rechaza la segunda.
            if (esConflictoDeHorario(e)) {
                throw new ReservaException(MENSAJE_CONFLICTO);
            }
            throw e;
        }

        return reserva;
    }

    /** Indica si la excepción proviene de la restricción de no solape de la base de datos. */
    static boolean esConflictoDeHorario(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            String mensaje = t.getMessage();
            if (mensaje != null && mensaje.contains(RESTRICCION_SIN_SOLAPE)) {
                return true;
            }
            if (t.getCause() == t) {
                break;
            }
        }
        return false;
    }

    public List<Reserva> listarMisReservas(Long usuarioId, Long espacioId, LocalDate fecha, String estado) {
        return reservaRepository.buscarPorUsuario(usuarioId, espacioId, fecha, estado);
    }

    public boolean puedeCancelarse(Reserva reserva) {
        return motivoNoCancelable(reserva).isEmpty();
    }

    public void cancelar(Long reservaId, Long usuarioId) {
        Reserva reserva = reservaRepository.buscarPorId(reservaId);
        if (reserva == null) {
            throw new ReservaException("La reserva solicitada no existe.");
        }
        if (!reserva.getUsuario().getId().equals(usuarioId)) {
            throw new ReservaException("No puede cancelar una reserva que pertenece a otro usuario.");
        }
        motivoNoCancelable(reserva).ifPresent(motivo -> {
            throw new ReservaException(motivo);
        });
        reserva.cancelar(LocalDateTime.now(reloj));
        reservaRepository.actualizar(reserva);
    }

    private Optional<String> motivoNoCancelable(Reserva reserva) {
        if (!reserva.estaActiva()) {
            return Optional.of("Solo se pueden cancelar reservas pendientes o aprobadas; " + "esta reserva está " + reserva.getEstado() + ".");
        }
        LocalDateTime inicio = LocalDateTime.of(reserva.getFechaReserva(), reserva.getHoraInicio());
        if (!inicio.isAfter(LocalDateTime.now(reloj))) {
            return Optional.of("No se puede cancelar una reserva que ya comenzó.");
        }
        return Optional.empty();
    }
}