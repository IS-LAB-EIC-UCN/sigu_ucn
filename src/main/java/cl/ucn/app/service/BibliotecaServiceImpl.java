package cl.ucn.app.service;

import cl.ucn.app.dto.EstadoLectorDTO;
import cl.ucn.app.model.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Implementación fachada que delega cada responsabilidad en su servicio especializado
 * (SRP, ISP, DIP). No instancia dependencias internamente con {@code new}.
 */
public class BibliotecaServiceImpl implements BibliotecaService {

    public static final long MONTO_MULTA_DIARIO = PoliticaMultaFija.MONTO_DIARIO_DEFECTO;

    private final CatalogoService catalogoService;
    private final PrestamoService prestamoService;
    private final MultaService multaService;

    public BibliotecaServiceImpl(CatalogoService catalogoService,
                                 PrestamoService prestamoService,
                                 MultaService multaService) {
        this.catalogoService = catalogoService;
        this.prestamoService = prestamoService;
        this.multaService = multaService;
    }

    @Override
    public Prestamo solicitarPrestamo(Long lectorId, Long ejemplarId, LocalDate fechaPrestamo) {
        return prestamoService.solicitarPrestamo(lectorId, ejemplarId, fechaPrestamo);
    }

    @Override
    public Prestamo registrarDevolucion(String codigoInventario, LocalDate fechaDevolucion,
                                        boolean ejemplarDanado, Long bibliotecarioId) {
        return prestamoService.registrarDevolucion(codigoInventario, fechaDevolucion, ejemplarDanado, bibliotecarioId);
    }

    @Override
    public List<Prestamo> consultarHistorialLector(Long lectorId) {
        return prestamoService.consultarHistorialLector(lectorId);
    }

    @Override
    public List<Prestamo> consultarHistorial(Long lectorId, String codigoInventario,
                                             EstadoPrestamo estado, LocalDate fechaDesde, LocalDate fechaHasta) {
        return prestamoService.consultarHistorial(lectorId, codigoInventario, estado, fechaDesde, fechaHasta);
    }

    @Override
    public List<Prestamo> consultarPrestamosActivos(Long lectorId) {
        return prestamoService.consultarPrestamosActivos(lectorId);
    }

    @Override
    public Optional<Bibliotecario> buscarBibliotecarioPorCorreo(String correo) {
        return prestamoService.buscarBibliotecarioPorCorreo(correo);
    }

    @Override
    public Multa generarMultaPorAtraso(Prestamo prestamo, LocalDate fechaDevolucion) {
        return multaService.generarMultaPorAtraso(prestamo, fechaDevolucion);
    }

    @Override
    public Multa registrarPagoMulta(Long multaId, LocalDate fechaPago) {
        return multaService.registrarPagoMulta(multaId, fechaPago);
    }

    @Override
    public List<Multa> consultarMultasPendientes(Long lectorId) {
        return multaService.consultarMultasPendientes(lectorId);
    }

    @Override
    public long calcularTotalAdeudado(Long lectorId) {
        return multaService.calcularTotalAdeudado(lectorId);
    }

    @Override
    public EstadoLectorDTO consultarEstadoLector(Long lectorId) {
        return multaService.consultarEstadoLector(lectorId);
    }

    @Override
    public EstadoLectorDTO consultarEstadoLectorPorRut(String rut) {
        return multaService.consultarEstadoLectorPorRut(rut);
    }

    @Override
    public List<Libro> buscarLibros(String termino) {
        return catalogoService.buscarLibros(termino);
    }

    @Override
    public Optional<Libro> buscarLibroPorId(Long libroId) {
        return catalogoService.buscarLibroPorId(libroId);
    }

    @Override
    public Libro registrarLibroConEjemplares(String isbn, String titulo, String editorial, int anio,
                                             Long categoriaId, List<Long> autoresIds,
                                             int cantidadEjemplares, String ubicacion) {
        return catalogoService.registrarLibroConEjemplares(
                isbn, titulo, editorial, anio, categoriaId, autoresIds, cantidadEjemplares, ubicacion);
    }

    @Override
    public Libro editarLibro(Long libroId, String titulo, String editorial, int anio,
                             Long categoriaId, List<Long> autoresIds) {
        return catalogoService.editarLibro(libroId, titulo, editorial, anio, categoriaId, autoresIds);
    }

    @Override
    public Ejemplar agregarEjemplar(Long libroId, String codigoInventario, String ubicacion) {
        return catalogoService.agregarEjemplar(libroId, codigoInventario, ubicacion);
    }

    @Override
    public Ejemplar enviarEjemplarAReparacion(Long ejemplarId) {
        return catalogoService.enviarEjemplarAReparacion(ejemplarId);
    }

    @Override
    public Ejemplar reintegrarEjemplarDisponible(Long ejemplarId) {
        return catalogoService.reintegrarEjemplarDisponible(ejemplarId);
    }

    @Override
    public Ejemplar darDeBajaEjemplar(Long ejemplarId) {
        return catalogoService.darDeBajaEjemplar(ejemplarId);
    }

    @Override
    public List<CategoriaLibro> listarCategorias() {
        return catalogoService.listarCategorias();
    }

    @Override
    public CategoriaLibro registrarCategoria(String nombre) {
        return catalogoService.registrarCategoria(nombre);
    }

    @Override
    public CategoriaLibro editarCategoria(Long categoriaId, String nuevoNombre) {
        return catalogoService.editarCategoria(categoriaId, nuevoNombre);
    }

    @Override
    public List<Autor> listarAutores() {
        return catalogoService.listarAutores();
    }

    @Override
    public Autor registrarAutor(String nombre) {
        return catalogoService.registrarAutor(nombre);
    }

    @Override
    public Autor editarAutor(Long autorId, String nuevoNombre) {
        return catalogoService.editarAutor(autorId, nuevoNombre);
    }
}
