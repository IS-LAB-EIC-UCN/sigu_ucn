package cl.ucn.app.repository;

import cl.ucn.app.model.Insumo;
import cl.ucn.app.model.MovimientoInventario;
import cl.ucn.app.model.TipoMovimiento;
import cl.ucn.app.model.Usuario;
import jakarta.persistence.TypedQuery;

import java.util.List;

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
            String jpql = "SELECT m FROM MovimientoInventario m JOIN FETCH m.insumo JOIN FETCH m.usuario"

                + (tipo != null ? " WHERE m.tipo = :tipo" : "")
                + " ORDER BY m.fecha DESC";
            return leer(em -> {
                TypedQuery<MovimientoInventario> query = em.createQuery(jpql, 
                    MovimientoInventario.class);
                if (tipo != null) {
                    query.setParameter("tipo", tipo);
                }
                return query.getResultList();
            });

        }
}