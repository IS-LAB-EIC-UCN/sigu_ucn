package cl.ucn.app.service;

import cl.ucn.app.dto.EstadoLectorDTO;
import cl.ucn.app.model.Multa;
import cl.ucn.app.model.Prestamo;

import java.time.LocalDate;
import java.util.List;

/**
 * Servicio segregado para generación y cobro de multas, bloqueo/desbloqueo y estado del lector
 * (RF-07, RF-08, RF-11, RF-12).
 */
public interface MultaService {
    Multa generarMultaPorAtraso(Prestamo prestamo, LocalDate fechaDevolucion);
    Multa registrarPagoMulta(Long multaId, LocalDate fechaPago);
    List<Multa> consultarMultasPendientes(Long lectorId);
    long calcularTotalAdeudado(Long lectorId);
    EstadoLectorDTO consultarEstadoLector(Long lectorId);
    EstadoLectorDTO consultarEstadoLectorPorRut(String rut);
}
