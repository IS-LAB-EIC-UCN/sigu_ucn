package cl.ucn.app.repository;

import cl.ucn.app.model.Producto;

import java.util.List;

// Contrato de persistencia para productos y stock de cafetería (SOLID: ISP y DIP).
public interface IProductoRepository {
    void save(Producto producto);

    Producto findById(Long id);

    void update(Producto producto);

    List<Producto> findAll();
}
