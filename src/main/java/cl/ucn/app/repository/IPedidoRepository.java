package cl.ucn.app.repository;

import cl.ucn.app.model.Pedido;
import cl.ucn.app.model.Producto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Function;

// Contrato de persistencia para pedidos de cafetería (SOLID: ISP y DIP).
public interface IPedidoRepository {
    // El pedido y su stock se confirman juntos o se revierten ante un error.
    Pedido enTransaccion(Function<Transaccion, Pedido> operacion);

    interface Transaccion {
        Pedido bloquearPedido(Long id);

        Producto bloquearProducto(Long id);

        void guardarNuevo(Pedido pedido);
    }

    Pedido findById(Long id);

    List<Pedido> findAll();

    List<Pedido> findByFechaBetween(LocalDateTime inicio, LocalDateTime fin);
}
