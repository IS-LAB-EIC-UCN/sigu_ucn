package cl.ucn.app.repository;

import cl.ucn.app.model.CategoriaLibro;
import java.util.List;
import java.util.Optional;

public interface CategoriaLibroRepository {
    Optional<CategoriaLibro> findById(Long id);
    Optional<CategoriaLibro> findByNombre(String nombre);
    List<CategoriaLibro> findAll();
    CategoriaLibro save(CategoriaLibro categoria);
    void update(CategoriaLibro categoria);
}
