package cl.ucn.app.routes;

import cl.ucn.app.controller.BibliotecaController;
import cl.ucn.app.controller.CatalogoController;
import cl.ucn.app.repository.*;
import cl.ucn.app.service.*;
import io.javalin.config.JavalinConfig;
import jakarta.persistence.PersistenceException;

/**
 * Punto de ensamblaje (Composition Root) y registro de rutas del módulo Biblioteca.
 * Centraliza la creación de implementaciones concretas y su inyección por constructor
 * hacia servicios y controladores (DIP, RNF-04).
 */
public final class BibliotecaRoutes {
    private BibliotecaRoutes() {}

    public static void register(JavalinConfig config) {
        LectorRepository lectorRepository = new LectorRepositoryImpl();
        EjemplarRepository ejemplarRepository = new EjemplarRepositoryImpl();
        PrestamoRepository prestamoRepository = new PrestamoRepositoryImpl();
        MultaRepository multaRepository = new MultaRepositoryImpl();

        PoliticaMulta politicaMulta = new PoliticaMultaFija();
        CatalogoService catalogoService = new CatalogoServiceImpl(
                new LibroRepositoryImpl(), ejemplarRepository,
                new CategoriaLibroRepositoryImpl(), new AutorRepositoryImpl()
        );
        MultaService multaService = new MultaServiceImpl(
                multaRepository, lectorRepository, prestamoRepository, politicaMulta
        );
        PrestamoService prestamoService = new PrestamoServiceImpl(
                prestamoRepository, ejemplarRepository, lectorRepository,
                new BibliotecarioRepositoryImpl(), multaService
        );
        LectorService lectorService = new LectorServiceImpl(lectorRepository);

        BibliotecaController controller = new BibliotecaController(
                catalogoService, prestamoService, multaService, lectorService);
        CatalogoController catalogoController = new CatalogoController(catalogoService);

        registrarRutasOperaciones(config, controller);
        registrarRutasCatalogo(config, catalogoController);
        registrarExcepciones(config, controller);
    }

    private static void registrarRutasOperaciones(JavalinConfig config, BibliotecaController controller) {
        config.routes.get("/biblioteca", controller::showIndex);
        config.routes.get("/biblioteca/historial", controller::showHistorial);
        config.routes.get("/biblioteca/lectores/estado", controller::showEstadoLector);
        config.routes.post("/biblioteca/lectores", controller::registrarLector);
        config.routes.post("/biblioteca/prestamos", controller::solicitarPrestamo);
        config.routes.post("/biblioteca/devoluciones", controller::registrarDevolucion);
        config.routes.post("/biblioteca/multas/pago", controller::registrarPagoMulta);
    }

    private static void registrarRutasCatalogo(JavalinConfig config, CatalogoController catalogoController) {
        config.routes.get("/biblioteca/catalogo", catalogoController::showCatalogoAdmin);
        config.routes.post("/biblioteca/libros", catalogoController::registrarLibro);
        config.routes.post("/biblioteca/libros/{id}/editar", catalogoController::editarLibro);
        config.routes.post("/biblioteca/libros/{id}/ejemplares", catalogoController::agregarEjemplar);
        config.routes.post("/biblioteca/ejemplares/{id}/estado", catalogoController::cambiarEstadoEjemplar);
        config.routes.post("/biblioteca/autores", catalogoController::registrarAutor);
        config.routes.post("/biblioteca/autores/{id}/editar", catalogoController::editarAutor);
        config.routes.post("/biblioteca/categorias", catalogoController::registrarCategoria);
        config.routes.post("/biblioteca/categorias/{id}/editar", catalogoController::editarCategoria);
    }

    private static void registrarExcepciones(JavalinConfig config, BibliotecaController controller) {
        config.routes.exception(ReglaNegocioException.class, controller::manejarReglaNegocio);
        config.routes.exception(DatosInvalidosException.class, controller::manejarDatosInvalidos);
        config.routes.exception(AccesoDenegadoException.class, controller::manejarAccesoDenegado);
        config.routes.exception(PersistenceException.class, controller::manejarErrorPersistencia);
    }
}
