package cl.ucn.app.service;

import cl.ucn.app.model.*;
import cl.ucn.app.repository.OcupacionEstacionamientoRepository;
import cl.ucn.app.service.IngresoEstacionamientoService.AccesoDenegadoException;
import jakarta.persistence.EntityManager;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * HU-07: registro de salida, cálculo del tiempo real de uso y liberación del espacio.
 */
public class SalidaEstacionamientoService {

    private final OcupacionEstacionamientoRepository repository;
    private final Clock clock;

    public SalidaEstacionamientoService() {
        this(new OcupacionEstacionamientoRepository(),
                Clock.system(ZoneId.of("America/Santiago")));
    }

    public SalidaEstacionamientoService(
            OcupacionEstacionamientoRepository repository,
            Clock clock) {

        this.repository = Objects.requireNonNull(repository);
        this.clock = Objects.requireNonNull(clock);
    }

    public void verificarEncargado(Long encargadoId) {
        repository.enTransaccion(
                em -> exigirEncargado(em, encargadoId));
    }

    public ResultadoSalida registrarSalida(
            Long encargadoId, String patente) {

        return repository.enTransaccion(em -> {

            exigirEncargado(em, encargadoId);
            Vehiculo vehiculo = exigirVehiculo(em, patente);

            // Bloquea el vehículo: dos salidas simultáneas no pueden cerrar la misma ocupación.
            repository.bloquearVehiculo(em, vehiculo);

            // HU-07-01: debe existir un ingreso activo.
            OcupacionEstacionamiento ocupacion =
                    repository.buscarOcupacionActivaPorVehiculo(
                            em, vehiculo.getId());

            if (ocupacion == null) {
                throw new IllegalArgumentException(
                        "El vehículo " + vehiculo.getPatente()
                        + " no tiene un ingreso activo. No se puede registrar la salida.");
            }

            // HU-07-02: hora real de salida, una sola vez y no anterior al ingreso.
            LocalDateTime ingreso = ocupacion.getFechaHoraIngreso();
            LocalDateTime salida = ahora();

            if (salida.isBefore(ingreso)) {
                throw new IllegalArgumentException(
                        "La hora de salida no puede ser anterior a la hora de ingreso.");
            }

            ocupacion.registrarSalida(salida);

            // HU-07-04: al guardar la salida el espacio queda libre.
            // No se modifican ni eliminan reservas (las futuras se mantienen).
            repository.guardarSalida(em, ocupacion);

            // HU-07-03: duración real entre ingreso y salida (no el horario reservado).
            Duration duracion = Duration.between(ingreso, salida);

            // HU-07-04: sobretiempo respecto al término de la reserva.
            ReservaEstacionamiento reserva = ocupacion.getReserva();
            long minutosSobretiempo = 0;

            if (reserva != null && salida.isAfter(reserva.getFechaHoraFin())) {
                minutosSobretiempo = Duration
                        .between(reserva.getFechaHoraFin(), salida)
                        .toMinutes();
            }

            Estacionamiento espacio = ocupacion.getEstacionamiento();

            LocalDateTime inicioReservaAfectada =
                    repository.buscarInicioReservaAfectada(
                            em,
                            espacio.getId(),
                            reserva == null ? null : reserva.getId(),
                            ingreso,
                            salida);

            return new ResultadoSalida(
                    ocupacion.getId(),
                    vehiculo.getPatente(),
                    espacio.getCodigo(),
                    ingreso,
                    salida,
                    duracion.toMinutes(),
                    minutosSobretiempo,
                    inicioReservaAfectada);
        });
    }

    public List<OcupacionActiva> listarOcupacionesActivas(Long encargadoId) {

        return repository.enTransaccion(em -> {

            exigirEncargado(em, encargadoId);

            LocalDateTime ahora = ahora();

            return repository.listarOcupacionesActivas(em)
                    .stream()
                    .map(o -> new OcupacionActiva(
                            o.getVehiculo().getPatente(),
                            o.getEstacionamiento().getCodigo(),
                            o.getFechaHoraIngreso(),
                            Duration.between(o.getFechaHoraIngreso(), ahora)
                                    .toMinutes()))
                    .toList();
        });
    }

    private Usuario exigirEncargado(
            EntityManager em, Long encargadoId) {

        Usuario encargado =
                repository.buscarUsuarioConRol(em, encargadoId);

        if (encargado == null
                || !Boolean.TRUE.equals(encargado.getActivo())
                || encargado.getRol() == null
                || !IngresoEstacionamientoService.ROL_ENCARGADO
                        .equals(encargado.getRol().getNombre())) {

            throw new AccesoDenegadoException();
        }

        return encargado;
    }

    private Vehiculo exigirVehiculo(
            EntityManager em, String patente) {

        String normalizada = patente == null ? ""
                : patente.strip().toUpperCase(Locale.ROOT);

        if (!normalizada.matches(
                "([A-Z]{4}[0-9]{2}|[A-Z]{2}[0-9]{4})")) {

            throw new IllegalArgumentException(
                    "Ingresa una patente válida (ej. ABCD12 o AB1234).");
        }

        Vehiculo vehiculo =
                repository.buscarPorPatente(em, normalizada);

        if (vehiculo == null) {
            throw new IllegalArgumentException(
                    "La patente no está registrada.");
        }

        return vehiculo;
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(clock)
                .truncatedTo(ChronoUnit.MICROS);
    }

    /** Convierte minutos en texto legible, por ejemplo "2 h 15 min". */
    public static String formatearMinutos(long minutos) {
        long horas = minutos / 60;
        long resto = minutos % 60;

        if (horas == 0) {
            return resto + " min";
        }

        return horas + " h " + resto + " min";
    }

    public record ResultadoSalida(
            Long id,
            String patente,
            String codigoEstacionamiento,
            LocalDateTime fechaHoraIngreso,
            LocalDateTime fechaHoraSalida,
            long minutosUso,
            long minutosSobretiempo,
            LocalDateTime inicioReservaAfectada) {

        public boolean conSobretiempo() {
            return minutosSobretiempo > 0;
        }

        public boolean afectoOtraReserva() {
            return inicioReservaAfectada != null;
        }
    }

    public record OcupacionActiva(
            String patente,
            String codigoEstacionamiento,
            LocalDateTime fechaHoraIngreso,
            long minutosTranscurridos) {
    }
}
