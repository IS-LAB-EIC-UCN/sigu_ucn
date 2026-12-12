package cl.ucn.app.service;

/**
 * Fachada unificada del módulo Biblioteca que compone los servicios segregados
 * ({@link CatalogoService}, {@link PrestamoService}, {@link MultaService}).
 * Los clientes que requieran solo un subconjunto de operaciones deben depender
 * directamente de la interfaz segregada correspondiente (ISP).
 */
public interface BibliotecaService extends CatalogoService, PrestamoService, MultaService {
}
