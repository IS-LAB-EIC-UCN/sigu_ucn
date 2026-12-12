package cl.ucn.app.service;

import cl.ucn.app.config.JPAUtil;
import cl.ucn.app.model.*;
import cl.ucn.app.repository.*;
import cl.ucn.app.util.IsbnValidator;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CatalogoServiceImpl implements CatalogoService {

    private static final int MAX_EJEMPLARES_POR_ALTA = 50;
    private static final int ANIO_MINIMO = 1450;

    private final LibroRepository libroRepository;
    private final EjemplarRepository ejemplarRepository;
    private final CategoriaLibroRepository categoriaRepository;
    private final AutorRepository autorRepository;

    public CatalogoServiceImpl(LibroRepository libroRepository, EjemplarRepository ejemplarRepository,
                               CategoriaLibroRepository categoriaRepository, AutorRepository autorRepository) {
        this.libroRepository = libroRepository;
        this.ejemplarRepository = ejemplarRepository;
        this.categoriaRepository = categoriaRepository;
        this.autorRepository = autorRepository;
    }

    @Override
    public List<Libro> buscarLibros(String termino) {
        return libroRepository.buscarPorCriterio(termino);
    }

    @Override
    public Optional<Libro> buscarLibroPorId(Long libroId) {
        return libroRepository.findById(libroId);
    }

    @Override
    public Libro registrarLibroConEjemplares(String isbn, String titulo, String editorial, int anio,
                                             Long categoriaId, List<Long> autoresIds,
                                             int cantidadEjemplares, String ubicacion) {
        return JPAUtil.runInTransaction(() -> {
            validarDatosNuevoLibro(isbn, titulo, categoriaId, autoresIds, cantidadEjemplares);
            validarEditorialYAnio(editorial, anio);
            validarLargoMaximo(ubicacion, 100, "ubicacion");
            CategoriaLibro categoria = obtenerCategoriaObligatoria(categoriaId);
            List<Autor> autores = resolverAutoresObligatorios(autoresIds);

            String isbnNormalizado = IsbnValidator.normalizar(isbn);
            Libro libro = new Libro(isbnNormalizado, titulo.trim(),
                    editorial == null ? "" : editorial.trim(), anio, categoria);
            libro.setAutores(autores);
            generarEjemplaresIniciales(libro, isbnNormalizado, cantidadEjemplares, ubicacion);
            return libroRepository.save(libro);
        });
    }

    @Override
    public Libro editarLibro(Long libroId, String titulo, String editorial, int anio,
                             Long categoriaId, List<Long> autoresIds) {
        return JPAUtil.runInTransaction(() -> {
            validarDatosEdicionLibro(titulo, categoriaId, autoresIds);
            validarEditorialYAnio(editorial, anio);
            Libro libro = libroRepository.findById(libroId)
                    .orElseThrow(() -> new DatosInvalidosException("libroId", "Libro no encontrado."));
            CategoriaLibro categoria = obtenerCategoriaObligatoria(categoriaId);
            List<Autor> autores = resolverAutoresObligatorios(autoresIds);

            libro.setTitulo(titulo.trim());
            libro.setEditorial(editorial == null ? "" : editorial.trim());
            libro.setAnioPublicacion(anio);
            libro.setCategoria(categoria);
            libro.setAutores(autores);
            libroRepository.update(libro);
            return libro;
        });
    }

    @Override
    public Ejemplar agregarEjemplar(Long libroId, String codigoInventario, String ubicacion) {
        return JPAUtil.runInTransaction(() -> {
            if (codigoInventario == null || codigoInventario.isBlank()) {
                throw new DatosInvalidosException("codigoInventario", "El código de inventario es obligatorio.");
            }
            String codigoLimpio = codigoInventario.trim();
            validarLargoMaximo(codigoLimpio, 50, "codigoInventario");
            validarLargoMaximo(ubicacion, 100, "ubicacion");
            if (ejemplarRepository.findByCodigoInventario(codigoLimpio).isPresent()) {
                throw new ReglaNegocioException("RN-10", "Ya existe un ejemplar con ese código de inventario.");
            }
            Libro libro = libroRepository.findById(libroId)
                    .orElseThrow(() -> new DatosInvalidosException("libroId", "Libro no encontrado."));
            String ubicacionFinal = (ubicacion == null || ubicacion.isBlank()) ? "General" : ubicacion.trim();
            return ejemplarRepository.save(new Ejemplar(codigoLimpio, ubicacionFinal, libro));
        });
    }

    @Override
    public Ejemplar enviarEjemplarAReparacion(Long ejemplarId) {
        return JPAUtil.runInTransaction(() -> {
            Ejemplar ejemplar = obtenerEjemplarObligatorio(ejemplarId);
            if (ejemplar.getEstado() != EstadoEjemplar.DISPONIBLE) {
                throw new ReglaNegocioException("RN-09",
                        "Solo un ejemplar DISPONIBLE puede enviarse a reparación directamente.");
            }
            ejemplar.marcarEnReparacion();
            ejemplarRepository.update(ejemplar);
            return ejemplar;
        });
    }

    @Override
    public Ejemplar reintegrarEjemplarDisponible(Long ejemplarId) {
        return JPAUtil.runInTransaction(() -> {
            Ejemplar ejemplar = obtenerEjemplarObligatorio(ejemplarId);
            if (ejemplar.getEstado() != EstadoEjemplar.EN_REPARACION) {
                throw new ReglaNegocioException("RN-09",
                        "Solo un ejemplar EN_REPARACION puede reintegrarse como DISPONIBLE.");
            }
            ejemplar.marcarDisponible();
            ejemplarRepository.update(ejemplar);
            return ejemplar;
        });
    }

    @Override
    public Ejemplar darDeBajaEjemplar(Long ejemplarId) {
        return JPAUtil.runInTransaction(() -> {
            Ejemplar ejemplar = obtenerEjemplarObligatorio(ejemplarId);
            if (ejemplar.getEstado() == EstadoEjemplar.PRESTADO) {
                throw new ReglaNegocioException("RN-09", "Un ejemplar PRESTADO no se puede dar de baja.");
            }
            ejemplar.darDeBaja();
            ejemplarRepository.update(ejemplar);
            return ejemplar;
        });
    }

    @Override
    public List<CategoriaLibro> listarCategorias() {
        return categoriaRepository.findAll();
    }

    @Override
    public CategoriaLibro registrarCategoria(String nombre) {
        String limpio = validarNombreObligatorio(nombre, "nombre", "El nombre de la categoría es obligatorio.");
        validarLargoMaximo(limpio, 100, "nombre");
        if (categoriaRepository.findByNombre(limpio).isPresent()) {
            throw new ReglaNegocioException("RN-10", "Ya existe una categoría con ese nombre.");
        }
        return categoriaRepository.save(new CategoriaLibro(limpio));
    }

    @Override
    public CategoriaLibro editarCategoria(Long categoriaId, String nuevoNombre) {
        return JPAUtil.runInTransaction(() -> {
            String limpio = validarNombreObligatorio(nuevoNombre, "nombre", "El nombre de la categoría es obligatorio.");
            validarLargoMaximo(limpio, 100, "nombre");
            CategoriaLibro categoria = obtenerCategoriaObligatoria(categoriaId);
            Optional<CategoriaLibro> existente = categoriaRepository.findByNombre(limpio);
            if (existente.isPresent() && !existente.get().getId().equals(categoriaId)) {
                throw new ReglaNegocioException("RN-10", "Ya existe otra categoría con ese nombre.");
            }
            categoria.setNombre(limpio);
            categoriaRepository.update(categoria);
            return categoria;
        });
    }

    @Override
    public List<Autor> listarAutores() {
        return autorRepository.findAll();
    }

    @Override
    public Autor registrarAutor(String nombre) {
        String limpio = validarNombreObligatorio(nombre, "nombre", "El nombre del autor es obligatorio.");
        validarLargoMaximo(limpio, 150, "nombre");
        if (autorRepository.findByNombre(limpio).isPresent()) {
            throw new ReglaNegocioException("RN-10", "Ya existe un autor con ese nombre.");
        }
        return autorRepository.save(new Autor(limpio));
    }

    @Override
    public Autor editarAutor(Long autorId, String nuevoNombre) {
        return JPAUtil.runInTransaction(() -> {
            String limpio = validarNombreObligatorio(nuevoNombre, "nombre", "El nombre del autor es obligatorio.");
            validarLargoMaximo(limpio, 150, "nombre");
            Autor autor = autorRepository.findById(autorId)
                    .orElseThrow(() -> new DatosInvalidosException("autorId", "Autor no encontrado."));
            Optional<Autor> existente = autorRepository.findByNombre(limpio);
            if (existente.isPresent() && !existente.get().getId().equals(autorId)) {
                throw new ReglaNegocioException("RN-10", "Ya existe otro autor con ese nombre.");
            }
            autor.setNombre(limpio);
            autorRepository.update(autor);
            return autor;
        });
    }

    private void validarDatosNuevoLibro(String isbn, String titulo, Long categoriaId,
                                        List<Long> autoresIds, int cantidadEjemplares) {
        if (!IsbnValidator.esValido(isbn)) {
            throw new DatosInvalidosException("isbn", "El ISBN no tiene un formato válido (10 o 13 dígitos).");
        }
        if (cantidadEjemplares <= 0 || cantidadEjemplares > MAX_EJEMPLARES_POR_ALTA) {
            throw new DatosInvalidosException("cantidadEjemplares",
                    "La cantidad de ejemplares debe estar entre 1 y " + MAX_EJEMPLARES_POR_ALTA + ".");
        }
        validarDatosEdicionLibro(titulo, categoriaId, autoresIds);
        if (libroRepository.findByIsbn(IsbnValidator.normalizar(isbn)).isPresent()) {
            throw new ReglaNegocioException("RN-10", "Ya existe un libro registrado con este ISBN.");
        }
    }

    private void validarDatosEdicionLibro(String titulo, Long categoriaId, List<Long> autoresIds) {
        if (titulo == null || titulo.trim().isBlank()) {
            throw new DatosInvalidosException("titulo", "El título del libro es obligatorio.");
        }
        validarLargoMaximo(titulo, 200, "titulo");
        if (autoresIds == null || autoresIds.isEmpty()) {
            throw new ReglaNegocioException("RN-11", "Todo libro debe tener al menos un autor.");
        }
        if (categoriaId == null) {
            throw new ReglaNegocioException("RN-11", "Todo libro debe tener exactamente una categoría.");
        }
    }

    private CategoriaLibro obtenerCategoriaObligatoria(Long categoriaId) {
        return categoriaRepository.findById(categoriaId)
                .orElseThrow(() -> new DatosInvalidosException("categoriaId", "Categoría no encontrada."));
    }

    private Ejemplar obtenerEjemplarObligatorio(Long ejemplarId) {
        return ejemplarRepository.findById(ejemplarId)
                .orElseThrow(() -> new DatosInvalidosException("ejemplarId", "Ejemplar no encontrado."));
    }

    private List<Autor> resolverAutoresObligatorios(List<Long> autoresIds) {
        List<Autor> autores = new ArrayList<>();
        for (Long autorId : autoresIds) {
            autorRepository.findById(autorId).ifPresent(autores::add);
        }
        if (autores.isEmpty()) {
            throw new ReglaNegocioException("RN-11", "Todo libro debe tener al menos un autor válido.");
        }
        return autores;
    }

    private void generarEjemplaresIniciales(Libro libro, String isbnNormalizado, int cantidad, String ubicacion) {
        String baseCodigo = "EJ-" + isbnNormalizado;
        String ubicacionFinal = (ubicacion == null || ubicacion.isBlank()) ? "General" : ubicacion.trim();
        for (int i = 1; i <= cantidad; i++) {
            String codigo = baseCodigo + "-" + String.format("%03d", i);
            libro.agregarEjemplar(new Ejemplar(codigo, ubicacionFinal, libro));
        }
    }

    private String validarNombreObligatorio(String nombre, String campo, String mensaje) {
        if (nombre == null || nombre.trim().isBlank()) {
            throw new DatosInvalidosException(campo, mensaje);
        }
        return nombre.trim();
    }

    private void validarEditorialYAnio(String editorial, int anio) {
        validarLargoMaximo(editorial, 100, "editorial");
        int maximo = java.time.Year.now().getValue() + 1;
        if (anio < ANIO_MINIMO || anio > maximo) {
            throw new DatosInvalidosException("anio", "El año debe estar entre " + ANIO_MINIMO + " y " + maximo + ".");
        }
    }

    private void validarLargoMaximo(String valor, int maximo, String campo) {
        if (valor != null && valor.trim().length() > maximo) {
            throw new DatosInvalidosException(campo, "El campo " + campo + " no puede superar " + maximo + " caracteres.");
        }
    }
}
