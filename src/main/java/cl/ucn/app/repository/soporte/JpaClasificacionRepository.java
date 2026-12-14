package cl.ucn.app.repository.soporte;

import cl.ucn.app.model.soporte.Categoria;
import cl.ucn.app.model.soporte.PrioridadTicket;
import cl.ucn.app.model.soporte.Ticket;

import java.util.NoSuchElementException;

public class JpaClasificacionRepository implements ClasificacionRepository {
    @Override
    public Ticket clasificarTicket(Long ticketId, Long categoriaId, Long tecnicoId) {
        return JpaSoporte.modificarComoTecnico(ticketId, tecnicoId, (em, ticket, tecnico) -> {
            Categoria categoria = em.find(Categoria.class, categoriaId);
            if (categoria == null) {
                throw new NoSuchElementException("La categoría no existe.");
            }
            ticket.clasificar(categoria, tecnico);
        });
    }

    @Override
    public Ticket definirPrioridad(Long ticketId, PrioridadTicket prioridad, Long tecnicoId) {
        return JpaSoporte.modificarComoTecnico(ticketId, tecnicoId,
                (em, ticket, tecnico) -> ticket.definirPrioridad(prioridad, tecnico));
    }
}
