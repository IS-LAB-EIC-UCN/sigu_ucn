package cl.ucn.app.service;

import cl.ucn.app.config.JPAUtil;
import cl.ucn.app.model.*;
import cl.ucn.app.repository.BibliotecarioRepository;
import cl.ucn.app.repository.EjemplarRepository;
import cl.ucn.app.repository.LectorRepository;
import cl.ucn.app.repository.PrestamoRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class PrestamoServiceImpl implements PrestamoService {

    private final PrestamoRepository prestamoRepository;
    private final EjemplarRepository ejemplarRepository;
    private final LectorRepository lectorRepository;
    private final BibliotecarioRepository bibliotecarioRepository;
    private final MultaService multaService;

    public PrestamoServiceImpl(PrestamoRepository prestamoRepository, EjemplarRepository ejemplarRepository,
                               LectorRepository lectorRepository, BibliotecarioRepository bibliotecarioRepository,
                               MultaService multaService) {
        this.prestamoRepository = prestamoRepository;
        this.ejemplarRepository = ejemplarRepository;
        this.lectorRepository = lectorRepository;
        this.bibliotecarioRepository = bibliotecarioRepository;
        this.multaService = multaService;
    }

    @Override
    public Prestamo solicitarPrestamo(Long lectorId, Long ejemplarId, LocalDate fechaPrestamo) {
        return JPAUtil.runInTransaction(() -> {
            Lector lector = lectorRepository.findById(lectorId)
                    .orElseThrow(() -> new DatosInvalidosException("lectorId", "Lector no encontrado."));
            validarAptitudLector(lector, fechaPrestamo);

            Ejemplar ejemplar = ejemplarRepository.findById(ejemplarId)
                    .orElseThrow(() -> new DatosInvalidosException("ejemplarId", "Ejemplar no encontrado."));
            // RN-01 con concurrencia: la segunda solicitud espera aquí y luego ve el ejemplar PRESTADO.
            ejemplarRepository.bloquearParaActualizar(ejemplar);
            validarDisponibilidadEjemplar(ejemplar);

            LocalDate fechaLimite = fechaPrestamo.plusDays(lector.getTipo().getDiasPlazo());
            Prestamo nuevoPrestamo = new Prestamo(lector, ejemplar, fechaPrestamo, fechaLimite);
            ejemplar.marcarPrestado();
            ejemplarRepository.update(ejemplar);
            return prestamoRepository.save(nuevoPrestamo);
        });
    }

    @Override
    public Prestamo registrarDevolucion(String codigoInventario, LocalDate fechaDevolucion,
                                        boolean ejemplarDanado, Long bibliotecarioId) {
        return JPAUtil.runInTransaction(() -> {
            Ejemplar ejemplar = ejemplarRepository.findByCodigoInventario(codigoInventario)
                    .orElseThrow(() -> new DatosInvalidosException("codigoInventario", "El código de inventario no existe."));
            // Dos devoluciones simultáneas: la segunda espera y luego no encuentra préstamo activo (RN-01).
            ejemplarRepository.bloquearParaActualizar(ejemplar);
            Prestamo prestamo = prestamoRepository.findActivoPorEjemplarId(ejemplar.getId())
                    .orElseThrow(() -> new ReglaNegocioException("RN-01", "El ejemplar no tiene un préstamo activo asociado."));

            if (bibliotecarioId != null) {
                bibliotecarioRepository.findById(bibliotecarioId).ifPresent(prestamo::setRecibidoPor);
            }
            prestamo.registrarDevolucion(fechaDevolucion);
            actualizarEstadoEjemplarDevuelto(ejemplar, ejemplarDanado);
            multaService.generarMultaPorAtraso(prestamo, fechaDevolucion);

            prestamoRepository.update(prestamo);
            return prestamo;
        });
    }

    @Override
    public List<Prestamo> consultarHistorialLector(Long lectorId) {
        return prestamoRepository.findByLectorId(lectorId);
    }

    @Override
    public List<Prestamo> consultarHistorial(Long lectorId, String codigoInventario,
                                             EstadoPrestamo estado, LocalDate fechaDesde, LocalDate fechaHasta) {
        if (fechaDesde != null && fechaHasta != null && fechaDesde.isAfter(fechaHasta)) {
            throw new DatosInvalidosException("fechaDesde",
                    "La fecha de inicio no puede ser posterior a la fecha de término.");
        }
        return prestamoRepository.buscarHistorial(lectorId, codigoInventario, estado, fechaDesde, fechaHasta);
    }

    @Override
    public List<Prestamo> consultarPrestamosActivos(Long lectorId) {
        return prestamoRepository.findByLectorIdAndEstado(lectorId, EstadoPrestamo.ACTIVO);
    }

    @Override
    public Optional<Bibliotecario> buscarBibliotecarioPorCorreo(String correo) {
        return bibliotecarioRepository.findByCorreo(correo);
    }

    private void validarAptitudLector(Lector lector, LocalDate fechaActual) {
        if (!lector.estaHabilitado()) {
            throw new ReglaNegocioException("RN-02", "Un lector BLOQUEADO no puede solicitar préstamos.");
        }
        List<Prestamo> activos = prestamoRepository.findByLectorIdAndEstado(lector.getId(), EstadoPrestamo.ACTIVO);
        for (Prestamo p : activos) {
            if (p.estaVencido(fechaActual)) {
                throw new ReglaNegocioException("RN-07",
                        "El lector tiene un préstamo vencido sin devolver: " + p.getEjemplar().getCodigoInventario());
            }
        }
        if (activos.size() >= lector.getTipo().getMaxPrestamos()) {
            throw new ReglaNegocioException("RN-08",
                    "El lector ha alcanzado el límite máximo de préstamos activos (" + lector.getTipo().getMaxPrestamos() + ").");
        }
    }

    private void validarDisponibilidadEjemplar(Ejemplar ejemplar) {
        if (ejemplar.getEstado() == EstadoEjemplar.EN_REPARACION || ejemplar.getEstado() == EstadoEjemplar.DADO_DE_BAJA) {
            throw new ReglaNegocioException("RN-09", "Un ejemplar en reparación o dado de baja no se puede prestar.");
        }
        if (!ejemplar.estaDisponible()) {
            throw new ReglaNegocioException("RN-01", "El ejemplar ya está prestado y no está disponible.");
        }
    }

    private void actualizarEstadoEjemplarDevuelto(Ejemplar ejemplar, boolean ejemplarDanado) {
        if (ejemplarDanado) {
            ejemplar.marcarEnReparacion();
        } else {
            ejemplar.marcarDisponible();
        }
        ejemplarRepository.update(ejemplar);
    }
}
