package cl.ucn.app.dto;

import cl.ucn.app.model.Lector;
import cl.ucn.app.model.Multa;
import cl.ucn.app.model.Prestamo;

import java.time.LocalDate;
import java.util.List;

/**
 * DTO que agrupa el estado completo de un lector (CU-09 / RF-12):
 * préstamos activos, multas pendientes, total adeudado y detección de vencimientos.
 */
public class EstadoLectorDTO {

    private final Lector lector;
    private final List<Prestamo> prestamosActivos;
    private final List<Multa> multasPendientes;
    private final long totalAdeudado;
    private final boolean tienePrestamosVencidos;

    public EstadoLectorDTO(Lector lector, List<Prestamo> prestamosActivos, List<Multa> multasPendientes) {
        this.lector = lector;
        this.prestamosActivos = prestamosActivos;
        this.multasPendientes = multasPendientes;
        this.totalAdeudado = multasPendientes.stream().mapToLong(Multa::getMonto).sum();
        LocalDate hoy = LocalDate.now();
        this.tienePrestamosVencidos = prestamosActivos.stream().anyMatch(p -> p.estaVencido(hoy));
    }

    public Lector getLector() {
        return lector;
    }

    public List<Prestamo> getPrestamosActivos() {
        return prestamosActivos;
    }

    public List<Multa> getMultasPendientes() {
        return multasPendientes;
    }

    public long getTotalAdeudado() {
        return totalAdeudado;
    }

    public boolean isTienePrestamosVencidos() {
        return tienePrestamosVencidos;
    }
}
