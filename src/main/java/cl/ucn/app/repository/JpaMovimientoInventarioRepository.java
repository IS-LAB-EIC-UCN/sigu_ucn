package cl.ucn.app.repository;

import cl.ucn.app.model.Insumo;
import cl.ucn.app.model.MovimientoInventario;
import cl.ucn.app.model.TipoMovimiento;
import cl.ucn.app.model.Usuario;
import jakarta.persistence.TypedQuery;

import java.util.List;
import java.time.LocalDateTime;
import java.util.ArrayList;

public class JpaMovimientoInventarioRepository extends JpaRepositorioBase
implements MovimientoInventarioRepository {

    @Override
    public MovimientoInventario registrar(Long insumoId, Long usuarioId,
        TipoMovimiento tipo, int cantidad) {
            return enTransaccion(em -> {
                Insumo insumo = JpaProductoRepository.bloquearInsumo(em, insumoId);
                if (tipo == TipoMovimiento.ENTRADA){
                    insumo.registrarEntrada(cantidad);
                } else {
                    insumo.registrarSalida(cantidad);
                }
                Usuario responsable = em.getReference(Usuario.class, usuarioId);
                MovimientoInventario movimiento = new MovimientoInventario(insumo, responsable, tipo, cantidad);
                em.persist(movimiento);
                return movimiento;
            });
        }

        @Override
        public List<MovimientoInventario> listar(TipoMovimiento tipo) {
           return listar(null, tipo, null, null);
        }
        @Override
        public List<MovimientoInventario> listar(Long insumoId, TipoMovimiento tipo,
            LocalDateTime desde, LocalDateTime hasta) {
                List<String> condiciones = new ArrayList<>();
            if (insumoId != null) {
                condiciones.add("m.insumo.id = :insumoId");
            }
            if (tipo != null) {
                condiciones.add("m.tipo = :tipo");
            }
            if (desde != null) {
                condiciones.add("m.fecha >= :desde");
            }
            if (hasta != null) {
                condiciones.add("m.fecha < :hasta");
            }
            String jpql = "SELECT m FROM MovimientoInventario m JOIN FETCH m.insumo JOIN FETCH m.usuario"
                + (condiciones.isEmpty() ? "" : " WHERE " + String.join(" AND ", condiciones))
                + " ORDER BY m.fecha DESC";
            return leer(em -> {
                TypedQuery<MovimientoInventario> query = em.createQuery(jpql,
                    MovimientoInventario.class);
                if (insumoId != null) {
                    query.setParameter("insumoId", insumoId);
                }
                if (tipo != null) {
                    query.setParameter("tipo", tipo);
                }
                if (desde != null) {
                    query.setParameter("desde", desde);
                }
                if (hasta != null) {
                    query.setParameter("hasta", hasta);
                }
                return query.getResultList();
            });
        
            }
}