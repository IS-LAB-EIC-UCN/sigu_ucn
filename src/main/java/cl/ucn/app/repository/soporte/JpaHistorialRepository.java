package cl.ucn.app.repository.soporte;

import cl.ucn.app.model.Usuario;
import cl.ucn.app.model.soporte.HistorialDetalle;
import cl.ucn.app.model.soporte.HistorialTicket;
import cl.ucn.app.model.soporte.Ticket;
import jakarta.persistence.LockModeType;

import java.util.List;

public class JpaHistorialRepository implements HistorialRepository {
    @Override
    public List<HistorialDetalle> listarHistorial(Long ticketId, Long usuarioId) {
        return JpaSoporte.enTransaccion(em -> {
            Usuario actor = JpaSoporte.buscarUsuarioActivo(em, usuarioId);
            Ticket ticket = JpaSoporte.buscarTicket(em, ticketId, LockModeType.PESSIMISTIC_READ);
            ticket.validarAccesoComentarios(actor);
            return em.createQuery(
                            "SELECT h FROM HistorialTicket h JOIN FETCH h.autor WHERE h.ticket.id = :ticketId " +
                                    "ORDER BY h.fechaCambio ASC, h.id ASC", HistorialTicket.class)
                    .setParameter("ticketId", ticketId).getResultList().stream()
                    .map(HistorialTicket::detalle).toList();
        });
    }
}
