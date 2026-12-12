package cl.ucn.app.service;

import cl.ucn.app.controller.BibliotecaController;
import cl.ucn.app.dto.EstadoLectorDTO;
import cl.ucn.app.model.*;
import cl.ucn.app.repository.*;
import cl.ucn.app.util.IsbnValidator;
import cl.ucn.app.util.RutValidator;
import io.javalin.http.Context;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class BibliotecaServiceUnitTest {

    @Mock private LibroRepository libroRepository;
    @Mock private EjemplarRepository ejemplarRepository;
    @Mock private PrestamoRepository prestamoRepository;
    @Mock private LectorRepository lectorRepository;
    @Mock private MultaRepository multaRepository;
    @Mock private BibliotecarioRepository bibliotecarioRepository;
    @Mock private CategoriaLibroRepository categoriaRepository;
    @Mock private AutorRepository autorRepository;

    private CatalogoService catalogoService;
    private MultaService multaService;
    private PrestamoService prestamoService;
    private LectorService lectorService;
    private BibliotecaService bibliotecaService;

    @BeforeEach
    public void setUp() {
        PoliticaMulta politicaMulta = new PoliticaMultaFija();
        catalogoService = new CatalogoServiceImpl(
                libroRepository, ejemplarRepository, categoriaRepository, autorRepository);
        multaService = new MultaServiceImpl(
                multaRepository, lectorRepository, prestamoRepository, politicaMulta);
        prestamoService = new PrestamoServiceImpl(
                prestamoRepository, ejemplarRepository, lectorRepository, bibliotecarioRepository, multaService);
        lectorService = new LectorServiceImpl(lectorRepository);
        bibliotecaService = new BibliotecaServiceImpl(catalogoService, prestamoService, multaService);
    }

    // -------------------------------------------------------------
    // PRUEBAS DE SOLICITUD DE PRÉSTAMO (RN-01, RN-02, RN-04, RN-07, RN-08)
    // -------------------------------------------------------------

    @Test
    @DisplayName("CP-01: Solicitar préstamo exitoso para lector habilitado y ejemplar disponible (RF-04, RN-04)")
    void solicitarPrestamoExitoso() {
        Lector lector = new Lector("11.111.111-1", "Ana Estudiante", "ana@alumnos.ucn.cl", TipoLector.ESTUDIANTE);
        lector.setId(1L);

        CategoriaLibro cat = new CategoriaLibro("Informática");
        Libro libro = new Libro("9789560011111", "Clean Code", "Editorial", 2020, cat);
        Ejemplar ejemplar = new Ejemplar("EJ-001", "Piso 1", libro);
        ejemplar.setId(10L);

        when(lectorRepository.findById(1L)).thenReturn(Optional.of(lector));
        when(ejemplarRepository.findById(10L)).thenReturn(Optional.of(ejemplar));
        when(prestamoRepository.findByLectorIdAndEstado(1L, EstadoPrestamo.ACTIVO)).thenReturn(Collections.emptyList());
        when(prestamoRepository.save(any(Prestamo.class))).thenAnswer(inv -> inv.getArgument(0));

        LocalDate hoy = LocalDate.now();
        Prestamo prestamo = bibliotecaService.solicitarPrestamo(1L, 10L, hoy);

        assertNotNull(prestamo);
        assertEquals(EstadoEjemplar.PRESTADO, ejemplar.getEstado());
        assertEquals(hoy.plusDays(TipoLector.ESTUDIANTE.getDiasPlazo()), prestamo.getFechaLimite());
        verify(ejemplarRepository).update(ejemplar);
        verify(prestamoRepository).save(any(Prestamo.class));
    }

    @Test
    @DisplayName("CP-02: Rechazar préstamo cuando el lector está bloqueado (RN-02)")
    void rechazarPrestamoLectorBloqueado() {
        Lector lector = new Lector("11.111.111-1", "Juan Bloqueado", "juan@ucn.cl", TipoLector.DOCENTE);
        lector.setId(2L);
        lector.bloquear();

        when(lectorRepository.findById(2L)).thenReturn(Optional.of(lector));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () ->
                bibliotecaService.solicitarPrestamo(2L, 10L, LocalDate.now())
        );
        assertEquals("RN-02", ex.getCodigoRegla());
        verify(prestamoRepository, never()).save(any());
    }

    @Test
    @DisplayName("CP-03: Rechazar préstamo cuando el ejemplar ya está prestado (RN-01)")
    void rechazarPrestamoEjemplarNoDisponible() {
        Lector lector = new Lector("11.111.111-1", "Carlos Lector", "carlos@ucn.cl", TipoLector.ESTUDIANTE);
        lector.setId(1L);

        CategoriaLibro cat = new CategoriaLibro("Informática");
        Libro libro = new Libro("9789560011111", "Arquitectura", "Editorial", 2021, cat);
        Ejemplar ejemplar = new Ejemplar("EJ-002", "Piso 2", libro);
        ejemplar.setId(20L);
        ejemplar.marcarPrestado();

        when(lectorRepository.findById(1L)).thenReturn(Optional.of(lector));
        when(prestamoRepository.findByLectorIdAndEstado(1L, EstadoPrestamo.ACTIVO)).thenReturn(Collections.emptyList());
        when(ejemplarRepository.findById(20L)).thenReturn(Optional.of(ejemplar));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () ->
                bibliotecaService.solicitarPrestamo(1L, 20L, LocalDate.now())
        );
        assertEquals("RN-01", ex.getCodigoRegla());
    }

    @Test
    @DisplayName("CP-04: Rechazar préstamo si el lector tiene un préstamo vencido no devuelto (RN-07)")
    void rechazarPrestamoLectorConPrestamoVencido() {
        Lector lector = new Lector("11.111.111-1", "Maria Atrasada", "maria@ucn.cl", TipoLector.ESTUDIANTE);
        lector.setId(1L);

        CategoriaLibro cat = new CategoriaLibro("Matemáticas");
        Libro libro = new Libro("9789560022222", "Cálculo", "Editorial", 2019, cat);
        Ejemplar ejVencido = new Ejemplar("EJ-VENCIDO", "Piso 1", libro);
        ejVencido.setId(99L);

        LocalDate hoy = LocalDate.now();
        Prestamo pVencido = new Prestamo(lector, ejVencido, hoy.minusDays(10), hoy.minusDays(3));

        when(lectorRepository.findById(1L)).thenReturn(Optional.of(lector));
        when(prestamoRepository.findByLectorIdAndEstado(1L, EstadoPrestamo.ACTIVO))
                .thenReturn(Collections.singletonList(pVencido));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () ->
                bibliotecaService.solicitarPrestamo(1L, 30L, hoy)
        );
        assertEquals("RN-07", ex.getCodigoRegla());
    }

    @Test
    @DisplayName("CP-05: Rechazar préstamo cuando el lector alcanza el cupo máximo permitido (RN-08)")
    void rechazarPrestamoExcedeCupoMaximo() {
        Lector lector = new Lector("11.111.111-1", "Pedro Lector", "pedro@ucn.cl", TipoLector.ESTUDIANTE);
        lector.setId(1L);

        CategoriaLibro cat = new CategoriaLibro("Química");
        Libro libro = new Libro("9789560033333", "Química", "Editorial", 2020, cat);

        LocalDate hoy = LocalDate.now();
        List<Prestamo> tresPrestamos = List.of(
                new Prestamo(lector, new Ejemplar("E1", "Piso 1", libro), hoy, hoy.plusDays(7)),
                new Prestamo(lector, new Ejemplar("E2", "Piso 1", libro), hoy, hoy.plusDays(7)),
                new Prestamo(lector, new Ejemplar("E3", "Piso 1", libro), hoy, hoy.plusDays(7))
        );

        when(lectorRepository.findById(1L)).thenReturn(Optional.of(lector));
        when(prestamoRepository.findByLectorIdAndEstado(1L, EstadoPrestamo.ACTIVO)).thenReturn(tresPrestamos);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () ->
                bibliotecaService.solicitarPrestamo(1L, 40L, hoy)
        );
        assertEquals("RN-08", ex.getCodigoRegla());
    }

    // -------------------------------------------------------------
    // PRUEBAS DE DEVOLUCIÓN Y MULTAS (RN-03, RN-05, RN-06)
    // -------------------------------------------------------------

    @Test
    @DisplayName("CP-06: Registrar devolución a tiempo deja ejemplar disponible y no genera multa (RF-05, RF-06)")
    void registrarDevolucionATiempo() {
        Lector lector = new Lector("11.111.111-1", "Laura", "laura@ucn.cl", TipoLector.ESTUDIANTE);
        lector.setId(1L);

        CategoriaLibro cat = new CategoriaLibro("Historia");
        Libro libro = new Libro("9789560044444", "Historia", "Editorial", 2018, cat);
        Ejemplar ejemplar = new Ejemplar("EJ-HIST-01", "Piso 3", libro);
        ejemplar.setId(10L);
        ejemplar.marcarPrestado();

        LocalDate fechaPrestamo = LocalDate.of(2026, 5, 1);
        LocalDate fechaLimite = LocalDate.of(2026, 5, 8);
        Prestamo prestamo = new Prestamo(lector, ejemplar, fechaPrestamo, fechaLimite);
        prestamo.setId(50L);

        when(ejemplarRepository.findByCodigoInventario("EJ-HIST-01")).thenReturn(Optional.of(ejemplar));
        when(prestamoRepository.findActivoPorEjemplarId(ejemplar.getId())).thenReturn(Optional.of(prestamo));

        LocalDate fechaDevolucion = LocalDate.of(2026, 5, 5);
        Prestamo devuelto = bibliotecaService.registrarDevolucion("EJ-HIST-01", fechaDevolucion, false, null);

        assertEquals(EstadoPrestamo.DEVUELTO, devuelto.getEstado());
        assertEquals(EstadoEjemplar.DISPONIBLE, ejemplar.getEstado());
        assertNull(devuelto.getMulta());
        verify(multaRepository, never()).save(any());
        verify(prestamoRepository).update(prestamo);
    }

    @Test
    @DisplayName("CP-07: Devolución tardía genera multa por días de atraso y bloquea al lector (RN-03, RN-05, RN-06)")
    void registrarDevolucionTardiaGeneraMultaYBloqueo() {
        Lector lector = new Lector("11.111.111-1", "Diego", "diego@ucn.cl", TipoLector.ESTUDIANTE);
        lector.setId(1L);

        CategoriaLibro cat = new CategoriaLibro("Física");
        Libro libro = new Libro("9789560055555", "Física Moderna", "Editorial", 2022, cat);
        Ejemplar ejemplar = new Ejemplar("EJ-FIS-01", "Piso 2", libro);
        ejemplar.setId(15L);
        ejemplar.marcarPrestado();

        LocalDate fechaPrestamo = LocalDate.of(2026, 5, 1);
        LocalDate fechaLimite = LocalDate.of(2026, 5, 8);
        Prestamo prestamo = new Prestamo(lector, ejemplar, fechaPrestamo, fechaLimite);
        prestamo.setId(60L);

        when(ejemplarRepository.findByCodigoInventario("EJ-FIS-01")).thenReturn(Optional.of(ejemplar));
        when(prestamoRepository.findActivoPorEjemplarId(ejemplar.getId())).thenReturn(Optional.of(prestamo));

        LocalDate fechaDevolucion = LocalDate.of(2026, 5, 11); // 3 días de atraso
        Prestamo devuelto = bibliotecaService.registrarDevolucion("EJ-FIS-01", fechaDevolucion, false, null);

        assertNotNull(devuelto.getMulta());
        assertEquals(3, devuelto.getMulta().getDiasAtraso());
        assertEquals(1500L, devuelto.getMulta().getMonto());
        assertEquals(EstadoLector.BLOQUEADO, lector.getEstado());

        verify(multaRepository).save(any(Multa.class));
        verify(lectorRepository).update(lector);
    }

    @Test
    @DisplayName("CP-08: Devolución con ejemplar dañado marca estado en reparación (RF-05)")
    void registrarDevolucionEjemplarDanado() {
        Lector lector = new Lector("11.111.111-1", "Sonia", "sonia@ucn.cl", TipoLector.DOCENTE);
        lector.setId(1L);

        CategoriaLibro cat = new CategoriaLibro("Arte");
        Libro libro = new Libro("9789560066666", "Arte Moderno", "Editorial", 2021, cat);
        Ejemplar ejemplar = new Ejemplar("EJ-ARTE-01", "Piso 1", libro);
        ejemplar.setId(25L);
        ejemplar.marcarPrestado();

        LocalDate fecha = LocalDate.now();
        Prestamo prestamo = new Prestamo(lector, ejemplar, fecha.minusDays(2), fecha.plusDays(10));
        prestamo.setId(70L);

        when(ejemplarRepository.findByCodigoInventario("EJ-ARTE-01")).thenReturn(Optional.of(ejemplar));
        when(prestamoRepository.findActivoPorEjemplarId(ejemplar.getId())).thenReturn(Optional.of(prestamo));

        bibliotecaService.registrarDevolucion("EJ-ARTE-01", fecha, true, null);

        assertEquals(EstadoEjemplar.EN_REPARACION, ejemplar.getEstado());
        verify(ejemplarRepository).update(ejemplar);
    }

    @Test
    @DisplayName("CP-09: Registrar pago de multa rehabilita al lector solo si no quedan deudas pendientes (RN-06, HU-03)")
    void registrarPagoMultaHabilitaLector() {
        Lector lector = new Lector("11.111.111-1", "Andrés", "andres@ucn.cl", TipoLector.ESTUDIANTE);
        lector.setId(1L);
        lector.bloquear();

        CategoriaLibro cat = new CategoriaLibro("Biología");
        Libro libro = new Libro("9789560077777", "Biología Celular", "Editorial", 2020, cat);
        Ejemplar ej = new Ejemplar("EJ-BIO-01", "Piso 1", libro);
        ej.setId(30L);

        Prestamo prestamo = new Prestamo(lector, ej, LocalDate.now().minusDays(10), LocalDate.now().minusDays(5));
        prestamo.setId(80L);
        Multa multa = new Multa(prestamo, 5, 2500L, LocalDate.now());
        multa.setId(100L);

        when(multaRepository.findById(100L)).thenReturn(Optional.of(multa));
        when(multaRepository.findByLectorIdAndEstado(lector.getId(), EstadoMulta.PENDIENTE))
                .thenReturn(Collections.emptyList());

        Multa pagada = bibliotecaService.registrarPagoMulta(100L, LocalDate.now());

        assertEquals(EstadoMulta.PAGADA, pagada.getEstado());
        assertEquals(EstadoLector.HABILITADO, lector.getEstado());
        verify(lectorRepository).update(lector);
    }

    @Test
    @DisplayName("CP-10: Rechazar registro de libro con ISBN no válido (RNF-02)")
    void registrarLibroIsbnInvalido() {
        DatosInvalidosException ex = assertThrows(DatosInvalidosException.class, () ->
                bibliotecaService.registrarLibroConEjemplares(
                        "123-INVALIDO", "Libro Test", "Editorial", 2023,
                        1L, List.of(1L), 2, "Piso 1"
                )
        );
        assertEquals("isbn", ex.getCampo());
        verify(libroRepository, never()).save(any());
    }

    @Test
    @DisplayName("CP-11: Rechazar registro de libro con ISBN duplicado (RN-10)")
    void registrarLibroIsbnDuplicado() {
        String isbn = "978-0-13-214301-1";
        CategoriaLibro cat = new CategoriaLibro("Filosofía");
        cat.setId(1L);
        Libro existente = new Libro(IsbnValidator.normalizar(isbn), "Existente", "Ed", 2019, cat);

        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(cat));
        when(libroRepository.findByIsbn(IsbnValidator.normalizar(isbn))).thenReturn(Optional.of(existente));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () ->
                bibliotecaService.registrarLibroConEjemplares(
                        isbn, "Nuevo Libro", "Ed", 2024,
                        1L, List.of(1L), 1, "Piso 1"
                )
        );
        assertEquals("RN-10", ex.getCodigoRegla());
    }

    @Test
    @DisplayName("CP-12: Validar algoritmo de RUT chileno con Módulo 11 (RutValidator, RNF-02)")
    void validarRutChileno() {
        assertTrue(RutValidator.esValido("11.111.111-1"));
        assertTrue(RutValidator.esValido("21.653.611-8"));
        assertTrue(RutValidator.esValido("216536118"));

        assertFalse(RutValidator.esValido("11.111.111-9"));
        assertFalse(RutValidator.esValido("abc"));
        assertFalse(RutValidator.esValido(""));
        assertFalse(RutValidator.esValido(null));
    }

    // -------------------------------------------------------------
    // PRUEBAS FASE 3: RF-09, RF-10, RF-12, SOLID (OCP/LSP) Y RNF-01/06
    // -------------------------------------------------------------

    @Test
    @DisplayName("CP-13: Impedir dar de baja un ejemplar PRESTADO y permitir reintegrar reparado (RF-10, RN-09, HU-07a)")
    void gestionarEstadoEjemplarRespetaRN09() {
        CategoriaLibro cat = new CategoriaLibro("Software");
        Libro libro = new Libro("9780132350884", "Clean Code", "Prentice", 2008, cat);

        Ejemplar prestado = new Ejemplar("EJ-P1", "A1", libro);
        prestado.setId(10L);
        prestado.marcarPrestado();

        Ejemplar enReparacion = new Ejemplar("EJ-R1", "A1", libro);
        enReparacion.setId(11L);
        enReparacion.marcarEnReparacion();

        when(ejemplarRepository.findById(10L)).thenReturn(Optional.of(prestado));
        when(ejemplarRepository.findById(11L)).thenReturn(Optional.of(enReparacion));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () ->
                catalogoService.darDeBajaEjemplar(10L));
        assertEquals("RN-09", ex.getCodigoRegla());

        Ejemplar reintegrado = catalogoService.reintegrarEjemplarDisponible(11L);
        assertEquals(EstadoEjemplar.DISPONIBLE, reintegrado.getEstado());
        verify(ejemplarRepository).update(enReparacion);
    }

    @Test
    @DisplayName("CP-14: Rechazar edición de libro sin autores o sin categoría (RF-10, RN-11, HU-07b)")
    void editarLibroSinAutoresOCategoriaFallaRN11() {
        ReglaNegocioException exSinAutores = assertThrows(ReglaNegocioException.class, () ->
                catalogoService.editarLibro(1L, "Título Editado", "Editorial", 2024, 1L, Collections.emptyList()));
        assertEquals("RN-11", exSinAutores.getCodigoRegla());

        ReglaNegocioException exSinCat = assertThrows(ReglaNegocioException.class, () ->
                catalogoService.editarLibro(1L, "Título Editado", "Editorial", 2024, null, List.of(1L)));
        assertEquals("RN-11", exSinCat.getCodigoRegla());
    }

    @Test
    @DisplayName("CP-15: Validar rango de fechas en consulta de historial (RF-09, RNF-02)")
    void consultarHistorialConRangoFechasInvalido() {
        LocalDate desde = LocalDate.of(2026, 10, 20);
        LocalDate hasta = LocalDate.of(2026, 10, 10);

        DatosInvalidosException ex = assertThrows(DatosInvalidosException.class, () ->
                prestamoService.consultarHistorial(1L, null, EstadoPrestamo.DEVUELTO, desde, hasta));
        assertEquals("fechaDesde", ex.getCampo());
    }

    @Test
    @DisplayName("CP-16: Consultar estado del lector calcula total adeudado correctamente (RF-12, HU-09)")
    void consultarEstadoLectorCalculaTotalAdeudado() {
        Lector lector = new Lector("33.333.333-3", "Estudiante Demo", "estudiante@sigu.cl", TipoLector.ESTUDIANTE);
        lector.setId(3L);
        lector.bloquear();

        Multa m1 = new Multa(new Prestamo(), 3, 1500L, LocalDate.now());
        Multa m2 = new Multa(new Prestamo(), 2, 1000L, LocalDate.now());

        when(lectorRepository.findById(3L)).thenReturn(Optional.of(lector));
        when(prestamoRepository.findByLectorIdAndEstado(3L, EstadoPrestamo.ACTIVO)).thenReturn(Collections.emptyList());
        when(multaRepository.findByLectorIdAndEstado(3L, EstadoMulta.PENDIENTE)).thenReturn(List.of(m1, m2));

        EstadoLectorDTO estado = multaService.consultarEstadoLector(3L);
        assertEquals(2500L, estado.getTotalAdeudado());
        assertEquals(2, estado.getMultasPendientes().size());
        assertFalse(estado.getLector().estaHabilitado());
    }

    @Test
    @DisplayName("CP-17: Sustitución polimórfica de PoliticaMulta respeta OCP y LSP (Sección 9 SOLID)")
    void politicaMultaPolimorfismoOcpLsp() {
        PoliticaMulta politicaPorDefecto = new PoliticaMultaFija();
        PoliticaMulta politicaPersonalizada = dias -> dias <= 0 ? 0L : dias * 1000L;

        assertEquals(0L, politicaPorDefecto.calcularMonto(0));
        assertEquals(0L, politicaPorDefecto.calcularMonto(-2));
        assertEquals(1500L, politicaPorDefecto.calcularMonto(3));

        MultaService servicioConOtraPolitica = new MultaServiceImpl(
                multaRepository, lectorRepository, prestamoRepository, politicaPersonalizada);

        Lector lector = new Lector("11.111.111-1", "Test", "test@sigu.cl", TipoLector.ESTUDIANTE);
        Prestamo prestamo = new Prestamo(lector, new Ejemplar(), LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 8));
        prestamo.registrarDevolucion(LocalDate.of(2026, 5, 10)); // 2 días atraso

        Multa multa = servicioConOtraPolitica.generarMultaPorAtraso(prestamo, LocalDate.of(2026, 5, 10));
        assertEquals(2000L, multa.getMonto());
    }

    @Test
    @DisplayName("CP-18: Controlador bloquea devolución de un Lector con HTTP 403 y formatea HTTP 409 (RNF-01, RNF-06)")
    void seguridadControlador403YErrores409() {
        BibliotecaController controller = new BibliotecaController(
                catalogoService, prestamoService, multaService, lectorService);
        Context ctx = mock(Context.class);

        when(ctx.sessionAttribute("usuarioNombre")).thenReturn("Estudiante Demo");
        when(ctx.sessionAttribute("usuarioRol")).thenReturn("ESTUDIANTE");

        AccesoDenegadoException ex403 = assertThrows(AccesoDenegadoException.class, () ->
                controller.registrarDevolucion(ctx));
        assertEquals(403, ex403.getStatusCode());

        // Verificar que el manejador de RNF-06 responde HTTP 409 con el ID de la regla y sin trazas internas
        when(ctx.header("Accept")).thenReturn("application/json");
        when(ctx.status(409)).thenReturn(ctx);
        controller.manejarReglaNegocio(new ReglaNegocioException("RN-08", "Límite alcanzado"), ctx);
        verify(ctx).status(409);
        verify(ctx).result("[RN-08] Límite alcanzado");
    }
}
