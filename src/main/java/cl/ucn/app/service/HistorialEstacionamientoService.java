
package cl.ucn.app.service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;

import cl.ucn.app.model.Usuario;
import cl.ucn.app.repository.OcupacionEstacionamientoRepository;
import cl.ucn.app.repository.ReservaEstacionamientoRepository;

public class HistorialEstacionamientoService {

    private static final String ROL_ADMIN = "ADMIN";
    private static final String ROL_ENCARGADO = "ENCARGADO_ESTACIONAMIENTO";

    private final ReservaEstacionamientoRepository reservaRepository;
    private final OcupacionEstacionamientoRepository ocupacionRepository;
    private final Clock clock;

    public HistorialEstacionamientoService() {
        this(
            new ReservaEstacionamientoRepository(),
            new OcupacionEstacionamientoRepository(),
            Clock.system(ZoneId.of("America/Santiago"))
        );
    }

    public HistorialEstacionamientoService(
            ReservaEstacionamientoRepository reservaRepository,
            OcupacionEstacionamientoRepository ocupacionRepository,
            Clock clock) {

        this.reservaRepository = Objects.requireNonNull(reservaRepository);
        this.ocupacionRepository = Objects.requireNonNull(ocupacionRepository);
        this.clock = Objects.requireNonNull(clock);
    }

    public Historial consultar(
            Long usuarioSesion,
            Long usuarioFiltro,
            String patente,
            LocalDate fechaDesde,
            LocalDate fechaHasta) {

        Usuario usuario = reservaRepository.findUsuarioConRol(usuarioSesion);

        if (usuario == null || !Boolean.TRUE.equals(usuario.getActivo())
                || usuario.getRol() == null) {
            throw new AccesoDenegadoException(
                    "Debes iniciar sesión con una cuenta activa.");
        }

        String rol = usuario.getRol().getNombre();

        boolean puedeVerTodos =
                ROL_ADMIN.equals(rol) || ROL_ENCARGADO.equals(rol);

        if (!puedeVerTodos
                && !"DOCENTE".equals(rol)
                && !"ESTUDIANTE".equals(rol)) {
            throw new AccesoDenegadoException(
                    "Tu rol no tiene permiso para consultar el historial.");
        }

        // Los usuarios normales solo pueden consultar sus propios registros.
        Long usuarioAplicado = puedeVerTodos
                ? usuarioFiltro
                : usuarioSesion;

        validarFechas(fechaDesde, fechaHasta);

        String patenteAplicada = patente == null || patente.isBlank()
                ? null
                : "%" + patente.strip().toUpperCase() + "%";

        LocalDateTime desde = fechaDesde == null
                ? null : fechaDesde.atStartOfDay();

        // La fecha final es inclusiva para el usuario.
        // En la consulta se utiliza el inicio del día siguiente.
        LocalDateTime hasta = fechaHasta == null
                ? null : fechaHasta.plusDays(1).atStartOfDay();

        LocalDateTime ahora = LocalDateTime.now(clock);
        List<ReservaHistorial> reservas =
                reservaRepository.buscarHistorial(
                        usuarioAplicado,
                        patenteAplicada,
                        desde,
                        hasta)
                .stream()
                .map(r -> new ReservaHistorial(
                        r.getId(),
                        r.getUsuario().getNombre(),
                        r.getVehiculo().getPatente(),
                        r.getEstacionamiento().getCodigo(),
                        r.getFechaHoraInicio(),
                        r.getFechaHoraFin(),
                        r.estadoVisible(ahora)))
                .toList();

        List<OcupacionHistorial> ocupaciones =
                ocupacionRepository.enTransaccion(em ->
                    ocupacionRepository.buscarHistorial(
                            em,
                            usuarioAplicado,
                            patenteAplicada,
                            desde,
                            hasta)
                    .stream()
                    .map(o -> {
                        boolean activa = o.getFechaHoraSalida() == null;

                        LocalDateTime fin = activa
                                ? ahora : o.getFechaHoraSalida();

                        long minutos = Math.max(
                                0,
                                Duration.between(
                                        o.getFechaHoraIngreso(), fin)
                                        .toMinutes());

                        return new OcupacionHistorial(
                                o.getId(),
                                o.getVehiculo().getPropietario().getNombre(),
                                o.getVehiculo().getPatente(),
                                o.getEstacionamiento().getCodigo(),
                                o.getFechaHoraIngreso(),
                                o.getFechaHoraSalida(),
                                minutos,
                                activa);
                    })
                    .toList()
                );

        return new Historial(reservas, ocupaciones, puedeVerTodos);
    }

    private void validarFechas(LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            throw new IllegalArgumentException(
                    "La fecha final no puede ser anterior a la fecha inicial.");
        }
    }

    public record Historial(
            List<ReservaHistorial> reservas,
            List<OcupacionHistorial> ocupaciones,
            boolean puedeVerTodos) {
    }

    public record ReservaHistorial(
            Long id,
            String nombreUsuario,
            String patente,
            String codigoEstacionamiento,
            LocalDateTime inicio,
            LocalDateTime fin,
            String estado) {
    }

    public record OcupacionHistorial(
            Long id,
            String nombreUsuario,
            String patente,
            String codigoEstacionamiento,
            LocalDateTime ingreso,
            LocalDateTime salida,
            long minutosUso,
            boolean activa) {
    }

    public static class AccesoDenegadoException extends RuntimeException {
        public AccesoDenegadoException(String mensaje) {
            super(mensaje);
        }
    }
}
