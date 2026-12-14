package cl.ucn.app.repository;

import cl.ucn.app.model.Categoria;

import java.util.List;

// Contrato de persistencia para categorías de cafetería (SOLID: ISP y DIP).
public interface ICategoriaRepository {
    void save(Categoria categoria);

    Categoria findById(Long id);

    Categoria findByNombre(String nombre);

    List<Categoria> findAll();
}
