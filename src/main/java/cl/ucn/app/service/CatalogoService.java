package cl.ucn.app.service;

import cl.ucn.app.model.Autor;
import cl.ucn.app.model.CategoriaLibro;
import cl.ucn.app.model.Ejemplar;
import cl.ucn.app.model.Libro;

import java.util.List;
import java.util.Optional;

/**
 * Servicio segregado para la gestión y búsqueda del catálogo bibliográfico (RF-02, RF-03, RF-10).
 */
public interface CatalogoService {
    List<Libro> buscarLibros(String termino);
    Optional<Libro> buscarLibroPorId(Long libroId);
    Libro registrarLibroConEjemplares(String isbn, String titulo, String editorial, int anio,
                                      Long categoriaId, List<Long> autoresIds, int cantidadEjemplares, String ubicacion);
    Libro editarLibro(Long libroId, String titulo, String editorial, int anio,
                      Long categoriaId, List<Long> autoresIds);
    Ejemplar agregarEjemplar(Long libroId, String codigoInventario, String ubicacion);
    Ejemplar enviarEjemplarAReparacion(Long ejemplarId);
    Ejemplar reintegrarEjemplarDisponible(Long ejemplarId);
    Ejemplar darDeBajaEjemplar(Long ejemplarId);

    List<CategoriaLibro> listarCategorias();
    CategoriaLibro registrarCategoria(String nombre);
    CategoriaLibro editarCategoria(Long categoriaId, String nuevoNombre);

    List<Autor> listarAutores();
    Autor registrarAutor(String nombre);
    Autor editarAutor(Long autorId, String nuevoNombre);
}
