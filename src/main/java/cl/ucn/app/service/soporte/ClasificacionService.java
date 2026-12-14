package cl.ucn.app.service.soporte;

import cl.ucn.app.model.soporte.Categoria;
import cl.ucn.app.model.soporte.PrioridadTicket;
import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.repository.soporte.CategoriaRepository;
import cl.ucn.app.repository.soporte.ClasificacionRepository;

import java.util.List;
import java.util.Objects;

import static cl.ucn.app.service.soporte.ValidacionesSoporte.validarId;

/** HU07 y HU08: el técnico asignado define la categoría y la prioridad del ticket. */
public class ClasificacionService {
    private final ClasificacionRepository tickets;
    private final CategoriaRepository categorias;
    private final AutorizacionSoporte autorizacion;

    public ClasificacionService(ClasificacionRepository tickets, CategoriaRepository categorias,
                                AutorizacionSoporte autorizacion) {
        this.tickets = Objects.requireNonNull(tickets);
        this.categorias = Objects.requireNonNull(categorias);
        this.autorizacion = Objects.requireNonNull(autorizacion);
    }

    public List<Categoria> listarCategorias(Long tecnicoId) {
        autorizacion.exigirTecnico(tecnicoId);
        return categorias.listar();
    }

    public Ticket clasificarTicket(Long ticketId, Long categoriaId, Long tecnicoId) {
        autorizacion.exigirTecnico(tecnicoId);
        validarId(ticketId, "Ticket");
        validarId(categoriaId, "Categoría");
        return tickets.clasificarTicket(ticketId, categoriaId, tecnicoId);
    }

    public Ticket definirPrioridad(Long ticketId, PrioridadTicket prioridad, Long tecnicoId) {
        autorizacion.exigirTecnico(tecnicoId);
        validarId(ticketId, "Ticket");
        if (prioridad == null) {
            throw new IllegalArgumentException("La prioridad es obligatoria.");
        }
        return tickets.definirPrioridad(ticketId, prioridad, tecnicoId);
    }
}
