package cl.ucn.app.integration;

import cl.ucn.app.dto.EstadoLectorDTO;
import cl.ucn.app.model.*;
import cl.ucn.app.repository.*;
import cl.ucn.app.service.*;
import org.junit.jupiter.api.*;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class BibliotecaIntegrationTest {

    private static BibliotecaService bibliotecaService;
    private static CatalogoService catalogoService;
    private static PrestamoService prestamoService;
    private static MultaService multaService;
    private static LectorService lectorService;

    private static CategoriaLibroRepository categoriaRepository;
    private static AutorRepository autorRepository;
    private static EjemplarRepository ejemplarRepository;
    private static PrestamoRepository prestamoRepository;
    private static MultaRepository multaRepository;
    private static LectorRepository lectorRepository;
    private static BibliotecarioRepository bibliotecarioRepository;

    @BeforeAll
    static void init() {
        categoriaRepository = new CategoriaLibroRepositoryImpl();
        autorRepository = new AutorRepositoryImpl();
        ejemplarRepository = new EjemplarRepositoryImpl();
        prestamoRepository = new PrestamoRepositoryImpl();
        multaRepository = new MultaRepositoryImpl();
        lectorRepository = new LectorRepositoryImpl();
        bibliotecarioRepository = new BibliotecarioRepositoryImpl();
        LibroRepository libroRepository = new LibroRepositoryImpl();

        catalogoService = new CatalogoServiceImpl(
                libroRepository, ejemplarRepository, categoriaRepository, autorRepository);
        multaService = new MultaServiceImpl(
                multaRepository, lectorRepository, prestamoRepository, new PoliticaMultaFija());
        prestamoService = new PrestamoServiceImpl(
                prestamoRepository, ejemplarRepository, lectorRepository, bibliotecarioRepository, multaService);
        bibliotecaService = new BibliotecaServiceImpl(catalogoService, prestamoService, multaService);
        lectorService = new LectorServiceImpl(lectorRepository);
    }

    @Test
    @Order(1)
    @DisplayName("IT-01: Persistencia integral de Lector, Categoría, Autor y Libro con Ejemplares (RF-01, RF-02)")
    void testPersistenciaEntidadesBase() {
        Lector lector = lectorService.registrarLector(
                "21.653.611-8", "Enzo Diaz", "enzo.diaz@alumnos.ucn.cl", TipoLector.ESTUDIANTE
        );
        assertNotNull(lector.getId());
        assertEquals(EstadoLector.HABILITADO, lector.getEstado());

        CategoriaLibro cat = catalogoService.registrarCategoria("Sistemas Distribuidos");
        assertNotNull(cat.getId());

        Autor autor = catalogoService.registrarAutor("Andrew Tanenbaum");
        assertNotNull(autor.getId());

        Libro libro = bibliotecaService.registrarLibroConEjemplares(
                "978-013-214-301-1", "Distributed Systems", "Pearson", 2023,
                cat.getId(), List.of(autor.getId()), 2, "Estante B-12"
        );

        assertNotNull(libro.getId());
        assertEquals(2, libro.getEjemplares().size());
        assertEquals(EstadoEjemplar.DISPONIBLE, libro.getEjemplares().get(0).getEstado());
    }

    @Test
    @Order(2)
    @DisplayName("IT-02: Flujo transaccional de Préstamo y Devolución a tiempo (RF-04, RF-05, RF-06)")
    void testFlujoPrestamoYDevolucionATiempo() {
        Lector lector = lectorService.buscarPorRut("21.653.611-8").orElseThrow();
        List<Libro> libros = bibliotecaService.buscarLibros("Distributed Systems");
        assertFalse(libros.isEmpty());

        Ejemplar ejemplar = libros.get(0).getEjemplares().get(0);
        LocalDate fechaPrestamo = LocalDate.now();

        Prestamo prestamo = bibliotecaService.solicitarPrestamo(lector.getId(), ejemplar.getId(), fechaPrestamo);
        assertNotNull(prestamo.getId());
        assertEquals(EstadoPrestamo.ACTIVO, prestamo.getEstado());

        Ejemplar ejemplarActualizado = ejemplarRepository.findById(ejemplar.getId()).orElseThrow();
        assertEquals(EstadoEjemplar.PRESTADO, ejemplarActualizado.getEstado());

        Prestamo devuelto = bibliotecaService.registrarDevolucion(
                ejemplar.getCodigoInventario(), fechaPrestamo.plusDays(2), false, null
        );

        assertEquals(EstadoPrestamo.DEVUELTO, devuelto.getEstado());
        assertNull(devuelto.getMulta());

        Ejemplar ejemplarDevuelto = ejemplarRepository.findById(ejemplar.getId()).orElseThrow();
        assertEquals(EstadoEjemplar.DISPONIBLE, ejemplarDevuelto.getEstado());
    }

    @Test
    @Order(3)
    @DisplayName("IT-03: Flujo transaccional de Devolución tardía, Generación de Multa y Bloqueo (RF-07, RF-08)")
    void testFlujoDevolucionTardiaGeneraMultaYBloqueo() {
        Lector lector = lectorService.buscarPorRut("21.653.611-8").orElseThrow();
        List<Libro> libros = bibliotecaService.buscarLibros("Distributed Systems");
        Ejemplar segundoEjemplar = libros.get(0).getEjemplares().get(1);

        LocalDate fechaPasada = LocalDate.now().minusDays(15);
        Prestamo prestamo = bibliotecaService.solicitarPrestamo(lector.getId(), segundoEjemplar.getId(), fechaPasada);
        assertNotNull(prestamo.getId());

        LocalDate fechaHoy = LocalDate.now();
        Prestamo devuelto = bibliotecaService.registrarDevolucion(
                segundoEjemplar.getCodigoInventario(), fechaHoy, false, null
        );

        assertNotNull(devuelto.getMulta());
        assertTrue(devuelto.getMulta().getDiasAtraso() > 0);
        assertTrue(devuelto.getMulta().getMonto() > 0);
        assertEquals(EstadoMulta.PENDIENTE, devuelto.getMulta().getEstado());

        Lector lectorEnBd = lectorRepository.findById(lector.getId()).orElseThrow();
        assertEquals(EstadoLector.BLOQUEADO, lectorEnBd.getEstado());
    }

    @Test
    @Order(4)
    @DisplayName("IT-04: Consulta de estado, Pago de Multa persistente y Reactivación de Lector (RF-11, RF-12)")
    void testPagoDeMultaYReactivacion() {
        EstadoLectorDTO estadoAntes = multaService.consultarEstadoLectorPorRut("21.653.611-8");
        assertTrue(estadoAntes.getTotalAdeudado() > 0);
        assertFalse(estadoAntes.getMultasPendientes().isEmpty());

        Multa multa = estadoAntes.getMultasPendientes().get(0);
        Multa pagada = bibliotecaService.registrarPagoMulta(multa.getId(), LocalDate.now());
        assertEquals(EstadoMulta.PAGADA, pagada.getEstado());

        EstadoLectorDTO estadoDespues = multaService.consultarEstadoLectorPorRut("21.653.611-8");
        assertEquals(0L, estadoDespues.getTotalAdeudado());
        assertEquals(EstadoLector.HABILITADO, estadoDespues.getLector().getEstado());
    }

    @Test
    @Order(5)
    @DisplayName("IT-05: Búsqueda avanzada de catálogo por título, autor o categoría (RF-03)")
    void testBusquedaAvanzadaCatalogo() {
        assertFalse(bibliotecaService.buscarLibros("Distributed").isEmpty());
        assertFalse(bibliotecaService.buscarLibros("Tanenbaum").isEmpty());
        assertFalse(bibliotecaService.buscarLibros("Sistemas").isEmpty());
    }

    @Test
    @Order(6)
    @DisplayName("IT-06: Consulta de historial de préstamos con filtros por estado y fechas (RF-09, HU-08)")
    void testConsultarHistorialConFiltros() {
        Lector lector = lectorService.buscarPorRut("21.653.611-8").orElseThrow();

        List<Prestamo> devueltos = prestamoService.consultarHistorial(
                lector.getId(), null, EstadoPrestamo.DEVUELTO,
                LocalDate.now().minusDays(30), LocalDate.now().plusDays(1));
        assertEquals(2, devueltos.size());

        List<Prestamo> activos = prestamoService.consultarHistorial(
                lector.getId(), null, EstadoPrestamo.ACTIVO, null, null);
        assertTrue(activos.isEmpty());
    }

    @Test
    @Order(7)
    @DisplayName("IT-07: Administración de catálogo: editar libro, reparar y dar de baja ejemplar (RF-10, HU-07a/b)")
    void testAdministrarCatalogoYEstadosEjemplar() {
        Libro libro = bibliotecaService.buscarLibros("Distributed").get(0);
        Long categoriaId = libro.getCategoria().getId();
        Long autorId = libro.getAutores().get(0).getId();

        Libro editado = catalogoService.editarLibro(
                libro.getId(), "Distributed Systems (4th Ed)", "Pearson Education", 2024,
                categoriaId, List.of(autorId));
        assertEquals("Distributed Systems (4th Ed)", editado.getTitulo());

        Ejemplar ejemplar = editado.getEjemplares().get(0);
        catalogoService.enviarEjemplarAReparacion(ejemplar.getId());
        assertEquals(EstadoEjemplar.EN_REPARACION, ejemplarRepository.findById(ejemplar.getId()).orElseThrow().getEstado());

        catalogoService.reintegrarEjemplarDisponible(ejemplar.getId());
        assertEquals(EstadoEjemplar.DISPONIBLE, ejemplarRepository.findById(ejemplar.getId()).orElseThrow().getEstado());

        catalogoService.darDeBajaEjemplar(ejemplar.getId());
        assertEquals(EstadoEjemplar.DADO_DE_BAJA, ejemplarRepository.findById(ejemplar.getId()).orElseThrow().getEstado());
    }

    @Test
    @Order(8)
    @DisplayName("IT-08: Atomicidad transaccional revierte cambios ante falla a mitad del préstamo (RNF-05)")
    void testRollbackTransaccionalAnteFallaEnPrestamo() {
        Lector lector = lectorService.buscarPorRut("21.653.611-8").orElseThrow();
        Libro libro = bibliotecaService.buscarLibros("Distributed").get(0);
        Ejemplar ejemplarDisponible = libro.getEjemplares().stream()
                .filter(Ejemplar::estaDisponible)
                .findFirst()
                .orElseThrow();

        // Repositorio de préstamos que falla al guardar después de que ejemplarRepository ya actualizó a PRESTADO
        PrestamoRepository repoConFalla = new PrestamoRepositoryImpl() {
            @Override
            public Prestamo save(Prestamo prestamo) {
                throw new RuntimeException("Falla simulada de persistencia a mitad de la transacción");
            }
        };

        PrestamoService servicioConFalla = new PrestamoServiceImpl(
                repoConFalla, ejemplarRepository, lectorRepository, bibliotecarioRepository, multaService);

        assertThrows(RuntimeException.class, () ->
                servicioConFalla.solicitarPrestamo(lector.getId(), ejemplarDisponible.getId(), LocalDate.now()));

        // Verificar que el rollback dejó el ejemplar en DISPONIBLE en la base de datos
        Ejemplar despuesDeFalla = ejemplarRepository.findById(ejemplarDisponible.getId()).orElseThrow();
        assertEquals(EstadoEjemplar.DISPONIBLE, despuesDeFalla.getEstado());
    }
}
