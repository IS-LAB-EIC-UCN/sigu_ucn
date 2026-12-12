package cl.ucn.app.service;

import cl.ucn.app.config.JPAUtil;
import cl.ucn.app.dto.EstadoLectorDTO;
import cl.ucn.app.model.*;
import cl.ucn.app.repository.LectorRepository;
import cl.ucn.app.repository.MultaRepository;
import cl.ucn.app.repository.PrestamoRepository;
import cl.ucn.app.util.RutValidator;

import java.time.LocalDate;
import java.util.List;

public class MultaServiceImpl implements MultaService {

    private final MultaRepository multaRepository;
    private final LectorRepository lectorRepository;
    private final PrestamoRepository prestamoRepository;
    private final PoliticaMulta politicaMulta;

    public MultaServiceImpl(MultaRepository multaRepository, LectorRepository lectorRepository,
                            PrestamoRepository prestamoRepository, PoliticaMulta politicaMulta) {
        this.multaRepository = multaRepository;
        this.lectorRepository = lectorRepository;
        this.prestamoRepository = prestamoRepository;
        this.politicaMulta = politicaMulta;
    }

    @Override
    public Multa generarMultaPorAtraso(Prestamo prestamo, LocalDate fechaDevolucion) {
        int diasAtraso = prestamo.calcularDiasAtraso();
        if (diasAtraso <= 0) {
            return null;
        }
        long monto = politicaMulta.calcularMonto(diasAtraso);
        Multa multa = new Multa(prestamo, diasAtraso, monto, fechaDevolucion);
        multaRepository.save(multa);
        prestamo.setMulta(multa);

        Lector lector = prestamo.getLector();
        lector.bloquear();
        lectorRepository.update(lector);
        return multa;
    }

    @Override
    public Multa registrarPagoMulta(Long multaId, LocalDate fechaPago) {
        return JPAUtil.runInTransaction(() -> {
            Multa multa = multaRepository.findById(multaId)
                    .orElseThrow(() -> new DatosInvalidosException("multaId", "Multa no encontrada."));
            // Dos pagos simultáneos: el segundo espera y luego ve la multa PAGADA (RN-06).
            multaRepository.bloquearParaActualizar(multa);
            if (!multa.estaPendiente()) {
                throw new ReglaNegocioException("RN-06", "La multa ya se encuentra pagada.");
            }
            multa.pagar(fechaPago);
            multaRepository.update(multa);

            Lector lector = multa.getPrestamo().getLector();
            List<Multa> pendientes = multaRepository.findByLectorIdAndEstado(lector.getId(), EstadoMulta.PENDIENTE);
            if (pendientes.isEmpty()) {
                lector.habilitar();
                lectorRepository.update(lector);
            }
            return multa;
        });
    }

    @Override
    public List<Multa> consultarMultasPendientes(Long lectorId) {
        return multaRepository.findByLectorIdAndEstado(lectorId, EstadoMulta.PENDIENTE);
    }

    @Override
    public long calcularTotalAdeudado(Long lectorId) {
        return consultarMultasPendientes(lectorId).stream()
                .mapToLong(Multa::getMonto)
                .sum();
    }

    @Override
    public EstadoLectorDTO consultarEstadoLector(Long lectorId) {
        Lector lector = lectorRepository.findById(lectorId)
                .orElseThrow(() -> new DatosInvalidosException("lectorId", "Lector no encontrado."));
        return construirEstado(lector);
    }

    @Override
    public EstadoLectorDTO consultarEstadoLectorPorRut(String rut) {
        if (!RutValidator.esValido(rut)) {
            throw new DatosInvalidosException("rut", "El RUT ingresado no es válido.");
        }
        String rutFormateado = RutValidator.formatear(rut);
        Lector lector = lectorRepository.findByRut(rutFormateado)
                .orElseThrow(() -> new DatosInvalidosException("rut", "No existe un lector registrado con ese RUT."));
        return construirEstado(lector);
    }

    private EstadoLectorDTO construirEstado(Lector lector) {
        List<Prestamo> activos = prestamoRepository.findByLectorIdAndEstado(lector.getId(), EstadoPrestamo.ACTIVO);
        List<Multa> pendientes = multaRepository.findByLectorIdAndEstado(lector.getId(), EstadoMulta.PENDIENTE);
        return new EstadoLectorDTO(lector, activos, pendientes);
    }
}
