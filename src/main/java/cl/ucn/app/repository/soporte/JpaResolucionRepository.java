package cl.ucn.app.repository.soporte;

import cl.ucn.app.model.soporte.EstadoTicket;
import cl.ucn.app.model.soporte.Ticket;

import java.util.List;

public class JpaResolucionRepository implements ResolucionRepository {
    @Override
    public List<Ticket> listarAsignados(Long tecnicoId) {
        return listarPorTecnicoYEstado(tecnicoId, EstadoTicket.ASIGNADO);
    }

    @Override
    public List<Ticket> listarEnResolucion(Long tecnicoId) {
        return listarPorTecnicoYEstado(tecnicoId, EstadoTicket.EN_RESOLUCION);
    }

    @Override
    public Ticket iniciarResolucion(Long ticketId, Long tecnicoId) {
        return JpaSoporte.modificarComoTecnico(ticketId, tecnicoId,
                (em, ticket, tecnico) -> ticket.iniciarResolucion(tecnico));
    }

    @Override
    public Ticket cerrarTicket(Long ticketId, Long tecnicoId, String resolucion) {
        return JpaSoporte.modificarComoTecnico(ticketId, tecnicoId, (em, ticket, tecnico) -> {
            ticket.registrarResolucion(resolucion, tecnico);
            ticket.cerrar(tecnico);
        });
    }

    private List<Ticket> listarPorTecnicoYEstado(Long tecnicoId, EstadoTicket estado) {
        return JpaSoporte.consultar(em -> em.createQuery(
                        "SELECT t FROM Ticket t LEFT JOIN FETCH t.categoria " +
                                "WHERE t.tecnicoAsignado.id = :tecnicoId " +
                                "AND t.estado = :estado " +
                                "ORDER BY t.fechaCreacion ASC", Ticket.class)
                .setParameter("tecnicoId", tecnicoId)
                .setParameter("estado", estado)
                .getResultList());
    }
}
