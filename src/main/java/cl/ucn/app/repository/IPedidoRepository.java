package cl.ucn.app.repository;

import cl.ucn.app.model.Pedido;

import java.time.LocalDateTime;
import java.util.List;

// Contrato de persistencia para pedidos de cafetería (SOLID: ISP y DIP).
public interface IPedidoRepository {
    void save(Pedido pedido);

    void update(Pedido pedido);

    Pedido findById(Long id);

    List<Pedido> findAll();

    List<Pedido> findByFechaBetween(LocalDateTime inicio, LocalDateTime fin);
}
