package cl.ucn.app.service;

import cl.ucn.app.model.Bibliotecario;
import cl.ucn.app.model.EstadoPrestamo;
import cl.ucn.app.model.Prestamo;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Servicio segregado para el ciclo de vida de préstamos, devoluciones e historial (RF-04, RF-05, RF-06, RF-09).
 */
public interface PrestamoService {
    Prestamo solicitarPrestamo(Long lectorId, Long ejemplarId, LocalDate fechaPrestamo);
    Prestamo registrarDevolucion(String codigoInventario, LocalDate fechaDevolucion,
                                 boolean ejemplarDanado, Long bibliotecarioId);
    List<Prestamo> consultarHistorialLector(Long lectorId);
    List<Prestamo> consultarHistorial(Long lectorId, String codigoInventario,
                                      EstadoPrestamo estado, LocalDate fechaDesde, LocalDate fechaHasta);
    List<Prestamo> consultarPrestamosActivos(Long lectorId);
    Optional<Bibliotecario> buscarBibliotecarioPorCorreo(String correo);
}
