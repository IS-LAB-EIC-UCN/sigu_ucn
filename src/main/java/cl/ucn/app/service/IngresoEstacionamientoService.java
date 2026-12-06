
package cl.ucn.app.service;

import cl.ucn.app.model.*;
import cl.ucn.app.repository.OcupacionEstacionamientoRepository;
import jakarta.persistence.EntityManager;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Objects;
import java.util.List;

public class IngresoEstacionamientoService {

    public static final String ROL_ENCARGADO =
            "ENCARGADO_ESTACIONAMIENTO";

    private final OcupacionEstacionamientoRepository repository;
    private final Clock clock;

    public IngresoEstacionamientoService() {
        this(new OcupacionEstacionamientoRepository(),
                Clock.system(ZoneId.of("America/Santiago")));
    }

    public IngresoEstacionamientoService(
            OcupacionEstacionamientoRepository repository,
            Clock clock) {

        this.repository = Objects.requireNonNull(repository);
        this.clock = Objects.requireNonNull(clock);
    }

    public void verificarEncargado(Long encargadoId) {
        repository.enTransaccion(
                em -> exigirEncargado(em, encargadoId));
    }

    public ResultadoIngreso registrarIngreso(
            Long encargadoId, String patente, Long autorizacionId) {

        return repository.enTransaccion(em -> {

            Usuario encargado = exigirEncargado(em, encargadoId);
            Vehiculo vehiculo = exigirVehiculo(em, patente);

            Long vehiculoId = vehiculo.getId();
            Long espacioId;

            if (autorizacionId == null) {

                espacioId = repository.buscarEspacioReservaVigente(
                        em, vehiculoId, ahora());

                if (espacioId == null) {
                    throw new IllegalArgumentException(
                            "No hay una reserva aprobada vigente para la patente. "
                            + "Verifica el horario o registra una autorización excepcional.");
                }

            } else {

                espacioId = repository.buscarEspacioAutorizacion(
                        em, autorizacionId, vehiculoId);

                if (espacioId == null) {
                    throw new IllegalArgumentException(
                            "La autorización no existe o no corresponde a esta patente.");
                }
            }

            Estacionamiento espacio =
                    bloquearYValidar(em, vehiculo, espacioId);

            LocalDateTime ahora = ahora();

            ReservaEstacionamiento reserva = null;
            AutorizacionIngreso autorizacion = null;

            if (autorizacionId == null) {

                reserva = repository.buscarReservaVigente(
                        em, vehiculoId, ahora);

                if (reserva == null
                        || !espacioId.equals(reserva.getEstacionamiento().getId())) {

                    throw new IllegalArgumentException(
                            "La reserva ya no está vigente para este espacio.");
                }

                if (!vehiculo.getPropietario().getId()
                        .equals(reserva.getUsuario().getId())) {

                    throw new IllegalArgumentException(
                            "La reserva no pertenece al propietario del vehículo.");
                }

            } else {

                autorizacion = repository.buscarAutorizacion(
                        em, autorizacionId);

                if (autorizacion == null
                        || !vehiculoId.equals(autorizacion.getVehiculo().getId())
                        || !espacioId.equals(autorizacion.getEstacionamiento().getId())
                        || !autorizacion.estaVigente(ahora)) {

                    throw new IllegalArgumentException(
                            "La autorización es inválida o está vencida.");
                }

                if (repository.autorizacionUtilizada(em, autorizacionId)) {
                    throw new IllegalArgumentException(
                            "La autorización ya fue utilizada.");
                }

                comprobarAusenciaDeConflictos(
                        em, vehiculo, espacio, ahora);
            }

            OcupacionEstacionamiento ocupacion =
                    new OcupacionEstacionamiento(
                            vehiculo, espacio, encargado,
                            reserva, autorizacion, ahora);

            repository.guardarOcupacion(em, ocupacion);

            return new ResultadoIngreso(
                    ocupacion.getId(),
                    vehiculo.getPatente(),
                    espacio.getCodigo(),
                    ahora,
                    autorizacion != null);
        });
    }


    private Usuario exigirEncargado(
            EntityManager em, Long encargadoId) {

        Usuario encargado =
                repository.buscarUsuarioConRol(em, encargadoId);

        if (encargado == null
                || !Boolean.TRUE.equals(encargado.getActivo())
                || encargado.getRol() == null
                || !ROL_ENCARGADO.equals(encargado.getRol().getNombre())) {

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

    private Estacionamiento bloquearYValidar(
            EntityManager em, Vehiculo vehiculo, Long espacioId) {

        Estacionamiento espacio =
                repository.bloquearEspacio(em, espacioId);

        if (espacio == null
                || !Boolean.TRUE.equals(espacio.getHabilitado())) {

            throw new IllegalArgumentException(
                    "El estacionamiento no existe o está deshabilitado.");
        }

        repository.bloquearVehiculo(em, vehiculo);

        Usuario propietario = vehiculo.getPropietario();

        if (!Boolean.TRUE.equals(propietario.getActivo())) {
            throw new IllegalArgumentException(
                    "El propietario del vehículo no tiene una cuenta activa.");
        }

        if (espacio.getTipo() == TipoEstacionamiento.DOCENTES
                && (propietario.getRol() == null
                        || !"DOCENTE".equals(propietario.getRol().getNombre()))) {

            throw new IllegalArgumentException(
                    "Este estacionamiento es exclusivo para docentes.");
        }

        if (repository.existeOcupacionActivaPorVehiculo(
                em, vehiculo.getId())) {

            throw new IllegalArgumentException(
                    "El vehículo ya tiene un ingreso activo.");
        }

        if (repository.existeOcupacionActivaPorEspacio(em, espacioId)) {
            throw new IllegalArgumentException(
                    "El estacionamiento está ocupado.");
        }

        return espacio;
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(clock)
                .truncatedTo(ChronoUnit.MICROS);
    }

    public record ResultadoIngreso(
            Long id,
            String patente,
            String codigoEstacionamiento,
            LocalDateTime fechaHoraIngreso,
            boolean excepcional) {
    }

    public static class AccesoDenegadoException
            extends RuntimeException {

        public AccesoDenegadoException() {
            super("Esta operación requiere una cuenta activa de encargado de estacionamiento.");
        }
    }

    public ResultadoAutorizacion autorizarIngreso(
            Long encargadoId, String patente,
            String codigo, String motivo) {

        return repository.enTransaccion(em -> {

            Usuario encargado = exigirEncargado(em, encargadoId);
            Vehiculo vehiculo = exigirVehiculo(em, patente);

            String codigoNormalizado = codigo == null ? ""
                    : codigo.strip().toUpperCase(Locale.ROOT);

            String motivoLimpio = motivo == null ? "" : motivo.strip();

            if (motivoLimpio.isEmpty() || motivoLimpio.length() > 255) {
                throw new IllegalArgumentException(
                        "Indica el motivo de la autorización (máximo 255 caracteres).");
            }

            Long espacioId = repository.buscarEspacioPorCodigo(
                    em, codigoNormalizado);

            if (espacioId == null) {
                throw new IllegalArgumentException(
                        "El estacionamiento no existe.");
            }

            Estacionamiento espacio =
                    bloquearYValidar(em, vehiculo, espacioId);

            LocalDateTime ahora = ahora();

            comprobarAusenciaDeConflictos(
                    em, vehiculo, espacio, ahora);

            AutorizacionIngreso autorizacion =
                    new AutorizacionIngreso(
                            vehiculo, espacio, encargado,
                            ahora, ahora.plusMinutes(30), motivoLimpio);

            repository.guardarAutorizacion(em, autorizacion);

            return new ResultadoAutorizacion(
                    autorizacion.getId(),
                    vehiculo.getPatente(),
                    espacio.getCodigo(),
                    autorizacion.getFechaHoraVencimiento());
        });
    }

    private void comprobarAusenciaDeConflictos(
            EntityManager em,
            Vehiculo vehiculo,
            Estacionamiento espacio,
            LocalDateTime ahora) {

        if (repository.existeReservaEnConflicto(
                em, vehiculo.getId(), espacio.getId(), ahora)) {

            throw new IllegalArgumentException(
                    "Hay una reserva pendiente o aprobada en conflicto con esta autorización.");
        }
    }

    public record ResultadoAutorizacion(
            Long id,
            String patente,
            String codigoEstacionamiento,
            LocalDateTime vencimiento) {
    }

    public OpcionesIngreso listarOpciones(Long encargadoId) {

        return repository.enTransaccion(em -> {

            exigirEncargado(em, encargadoId);

            LocalDateTime ahora = ahora();

            List<OpcionAutorizacion> autorizaciones =
                    repository.listarAutorizacionesVigentes(em, ahora)
                            .stream()
                            .map(a -> new OpcionAutorizacion(
                                    a.getId(),
                                    a.getVehiculo().getPatente(),
                                    a.getEstacionamiento().getCodigo()))
                            .toList();

            return new OpcionesIngreso(
                    repository.listarPatentes(em),
                    repository.listarCodigosDisponibles(em, ahora),
                    autorizaciones);
        });
    }

    public record OpcionAutorizacion(
            Long id,
            String patente,
            String codigo) {
    }

    public record OpcionesIngreso(
            List<String> patentes,
            List<String> codigos,
            List<OpcionAutorizacion> autorizaciones) {
    }
}
