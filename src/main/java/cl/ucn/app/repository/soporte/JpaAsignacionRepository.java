package cl.ucn.app.repository.soporte;

import cl.ucn.app.model.Usuario;
import cl.ucn.app.model.soporte.EstadoTicket;
import cl.ucn.app.model.soporte.Ticket;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.NoSuchElementException;

public class JpaAsignacionRepository implements AsignacionRepository {
    @Override
    public List<Ticket> listarPendientes() {
        return JpaSoporte.consultar(em -> em.createQuery(
                        "SELECT t FROM Ticket t LEFT JOIN FETCH t.categoria " +
                                "WHERE t.estado = :estado " +
                                "AND t.tecnicoAsignado IS NULL " +
                                "ORDER BY t.fechaCreacion ASC", Ticket.class)
                .setParameter("estado", EstadoTicket.CREADO)
                .getResultList());
    }

    @Override
    public Ticket asignarTecnico(Long ticketId, Long tecnicoId, Long administradorId) {
        return JpaSoporte.enTransaccion(em -> {
            Ticket ticket = JpaSoporte.buscarTicket(em, ticketId, LockModeType.PESSIMISTIC_WRITE);
            Usuario tecnico = em.find(Usuario.class, tecnicoId);
            if (tecnico == null) {
                throw new NoSuchElementException("El técnico no existe.");
            }
            Usuario administrador = em.find(Usuario.class, administradorId);
            if (administrador == null) {
                throw new NoSuchElementException("El administrador no existe.");
            }
            ticket.asignarTecnico(tecnico, administrador);
            return ticket;
        });
    }
}
