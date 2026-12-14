package cl.ucn.app.repository.soporte;

import cl.ucn.app.model.soporte.FiltroTickets;
import cl.ucn.app.model.soporte.Ticket;

import java.util.List;

public class JpaConsultaTicketRepository implements ConsultaTicketRepository {
    @Override
    public List<Ticket> filtrar(FiltroTickets filtro) {
        return JpaSoporte.consultar(em -> {
            JpaSoporte.buscarUsuarioActivo(em, filtro.actorId());
            return em.createQuery("SELECT DISTINCT t FROM Ticket t " +
                            "LEFT JOIN FETCH t.categoria LEFT JOIN FETCH t.tecnicoAsignado ta " +
                            "WHERE (:verTodos = true OR t.usuario.id = :actorId " +
                            "OR (:incluirAsignados = true AND ta.id = :actorId)) " +
                            "AND (:estado IS NULL OR t.estado = :estado) " +
                            "AND (:prioridad IS NULL OR t.prioridad = :prioridad) " +
                            "AND (:tecnicoId IS NULL OR ta.id = :tecnicoId) " +
                            "ORDER BY t.fechaCreacion DESC, t.id DESC", Ticket.class)
                    .setParameter("verTodos", filtro.verTodos())
                    .setParameter("incluirAsignados", filtro.incluirAsignados())
                    .setParameter("actorId", filtro.actorId())
                    .setParameter("estado", filtro.estado())
                    .setParameter("prioridad", filtro.prioridad())
                    .setParameter("tecnicoId", filtro.tecnicoId())
                    .getResultList();
        });
    }
}
