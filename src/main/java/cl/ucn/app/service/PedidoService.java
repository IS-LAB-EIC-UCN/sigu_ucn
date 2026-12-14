package cl.ucn.app.service;

import cl.ucn.app.model.DetallePedido;
import cl.ucn.app.model.Pedido;
import cl.ucn.app.model.Producto;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.repository.IPedidoRepository;
import cl.ucn.app.repository.IPedidoRepository.Transaccion;
import cl.ucn.app.repository.PedidoRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public class PedidoService {

    private final IPedidoRepository pedidoRepository;

    public PedidoService() {
        this(new PedidoRepository());
    }

    public PedidoService(IPedidoRepository pedidoRepository) {
        this.pedidoRepository = Objects.requireNonNull(pedidoRepository);
    }

    public List<Pedido> listarHistorial() {
        return pedidoRepository.findAll();
    }

    public Pedido buscarPedido(Long pedidoId) {
        if (pedidoId == null || pedidoId <= 0) {
            throw new IllegalArgumentException("Debe seleccionar un pedido válido.");
        }
        Pedido pedido = pedidoRepository.findById(pedidoId);
        if (pedido == null) {
            throw new IllegalArgumentException("El pedido seleccionado no existe.");
        }
        return pedido;
    }

    public List<Pedido> filtrarVentas(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null) {
            throw new IllegalArgumentException("Debe indicar fecha de inicio y de término.");
        }
        if (desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha de inicio no puede ser posterior a la de término.");
        }
        return pedidoRepository
                .findByFechaBetween(desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay().minusNanos(1000))
                .stream().filter(Pedido::esVenta).toList();
    }

    public Pedido crearPedido(Usuario usuario, Map<Long, Integer> productos) {
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalArgumentException("Debe haber un usuario con sesión activa.");
        }
        validarProductos(productos);

        return pedidoRepository.enTransaccion(tx -> {
            Pedido pedido = new Pedido(usuario);
            // Se bloquean los productos en el mismo orden al crear, agregar y anular.
            for (Map.Entry<Long, Integer> item : new TreeMap<>(productos).entrySet()) {
                Producto producto = descontarStock(tx, item.getKey(), item.getValue());
                pedido.getDetalles().add(new DetallePedido(pedido, producto, item.getValue(), producto.getPrecio()));
            }
            pedido.recalcularTotal();
            Monto.validar(pedido.getTotal(), "El total del pedido");
            tx.guardarNuevo(pedido);
            return pedido;
        });
    }

    public Pedido agregarProductos(Long pedidoId, Map<Long, Integer> productos) {
        if (pedidoId == null || pedidoId <= 0) {
            throw new IllegalArgumentException("Debe seleccionar un pedido válido.");
        }
        validarProductos(productos);

        return pedidoRepository.enTransaccion(tx -> {
            Pedido pedido = bloquearPedido(tx, pedidoId);
            if (!"PENDIENTE".equals(pedido.getEstado())) {
                throw new IllegalArgumentException("Solo se pueden agregar productos a pedidos pendientes.");
            }
            for (Map.Entry<Long, Integer> item : new TreeMap<>(productos).entrySet()) {
                Producto producto = descontarStock(tx, item.getKey(), item.getValue());
                DetallePedido existente = pedido.getDetalles().stream()
                        .filter(d -> d.getProducto().getId().equals(producto.getId()))
                        .findFirst().orElse(null);
                if (existente != null) {
                    // Se conserva el precio de la primera unidad del pedido.
                    existente.setCantidad(sumarUnidades(existente.getCantidad(), item.getValue()));
                } else {
                    pedido.getDetalles()
                            .add(new DetallePedido(pedido, producto, item.getValue(), producto.getPrecio()));
                }
            }
            pedido.recalcularTotal();
            Monto.validar(pedido.getTotal(), "El total del pedido");
            return pedido;
        });
    }

    public Pedido avanzarEstado(Long pedidoId) {
        return avanzarEstado(pedidoId, new TransicionAdmin());
    }

    public Pedido avanzarEstado(Long pedidoId, ReglaTransicionEstado regla) {
        if (pedidoId == null || pedidoId <= 0) {
            throw new IllegalArgumentException("Debe seleccionar un pedido válido.");
        }
        if (regla == null) {
            throw new IllegalArgumentException("No tiene permisos para cambiar el estado del pedido.");
        }
        return pedidoRepository.enTransaccion(tx -> {
            Pedido pedido = bloquearPedido(tx, pedidoId);
            String siguiente = regla.siguienteEstadoPermitido(pedido.getEstado());
            if (siguiente == null) {
                throw new IllegalArgumentException(
                        "No puede avanzar el pedido desde el estado " + pedido.getEstado() + ".");
            }
            pedido.setEstado(siguiente);
            return pedido;
        });
    }

    public Pedido anularPedido(Long pedidoId) {
        if (pedidoId == null || pedidoId <= 0) {
            throw new IllegalArgumentException("Debe seleccionar un pedido válido.");
        }
        return pedidoRepository.enTransaccion(tx -> {
            Pedido pedido = bloquearPedido(tx, pedidoId);
            if (pedido.estaFinalizado()) {
                throw new IllegalArgumentException("El pedido ya está " + pedido.getEstado() + ", no se puede anular.");
            }
            List<DetallePedido> detalles = new ArrayList<>(pedido.getDetalles());
            detalles.sort(Comparator.comparing(d -> d.getProducto().getId()));
            for (DetallePedido d : detalles) {
                Producto producto = bloquearProducto(tx, d.getProducto().getId());
                producto.setStock(sumarUnidades(producto.getStock(), d.getCantidad()));
            }
            pedido.setEstado("ANULADO");
            return pedido;
        });
    }

    private int sumarUnidades(int actuales, int adicionales) {
        if (adicionales > Integer.MAX_VALUE - actuales) {
            throw new IllegalArgumentException("La cantidad supera el máximo de unidades permitido.");
        }
        return actuales + adicionales;
    }

    private void validarProductos(Map<Long, Integer> productos) {
        if (productos == null || productos.isEmpty()) {
            throw new IllegalArgumentException("El pedido debe tener al menos un producto.");
        }
        for (Map.Entry<Long, Integer> item : productos.entrySet()) {
            if (item.getKey() == null || item.getKey() <= 0) {
                throw new IllegalArgumentException("Debe seleccionar un producto válido.");
            }
            if (item.getValue() == null || item.getValue() <= 0) {
                throw new IllegalArgumentException("La cantidad debe ser mayor a cero.");
            }
        }
    }

    private Pedido bloquearPedido(Transaccion tx, Long id) {
        Pedido pedido = tx.bloquearPedido(id);
        if (pedido == null) {
            throw new IllegalArgumentException("El pedido seleccionado no existe.");
        }
        return pedido;
    }

    private Producto bloquearProducto(Transaccion tx, Long id) {
        Producto producto = tx.bloquearProducto(id);
        if (producto == null) {
            throw new IllegalArgumentException("El producto seleccionado no existe.");
        }
        return producto;
    }

    private Producto descontarStock(Transaccion tx, Long productoId, int cantidad) {
        Producto producto = bloquearProducto(tx, productoId);
        if (producto.getStock() < cantidad) {
            throw new IllegalArgumentException("Stock insuficiente para " + producto.getNombre()
                    + ": quedan " + producto.getStock() + ".");
        }
        producto.setStock(producto.getStock() - cantidad);
        return producto;
    }
}
