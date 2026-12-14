package cl.ucn.app.repository.soporte;

import cl.ucn.app.model.soporte.Ticket;

public class JpaCreacionTicketRepository implements CreacionTicketRepository {
    @Override
    public Ticket guardar(Ticket ticket) {
        return JpaSoporte.enTransaccion(em -> {
            em.persist(ticket);
            return ticket;
        });
    }
}
