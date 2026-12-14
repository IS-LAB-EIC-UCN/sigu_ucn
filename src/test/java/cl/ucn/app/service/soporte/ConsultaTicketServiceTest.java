package cl.ucn.app.service.soporte;

import cl.ucn.app.model.soporte.EstadoTicket;
import cl.ucn.app.model.soporte.FiltroTickets;
import cl.ucn.app.model.soporte.PrioridadTicket;
import cl.ucn.app.repository.soporte.ConsultaTicketRepository;
import cl.ucn.app.repository.soporte.PermisosSoporteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsultaTicketServiceTest {

    @Mock
    private ConsultaTicketRepository tickets;
    @Mock
    private PermisosSoporteRepository permisos;

    private ConsultaTicketService service;

    @BeforeEach
    void setUp() {
        service = new ConsultaTicketService(tickets, new AutorizacionSoporte(permisos));
    }

    @Test
    void filtrar_administrador_veTodosLosTickets() {
        when(permisos.esAdministrador(1L)).thenReturn(true);

        service.filtrar(1L, EstadoTicket.ASIGNADO, null, null);

        verify(tickets).filtrar(new FiltroTickets(1L, true, false, EstadoTicket.ASIGNADO, null, null));
    }

    @Test
    void filtrar_tecnico_incluyeAsignadosPeroNoVeTodos() {
        when(permisos.esTecnico(4L)).thenReturn(true);

        service.filtrar(4L, null, PrioridadTicket.ALTA, null);

        verify(tickets).filtrar(new FiltroTickets(4L, false, true, null, PrioridadTicket.ALTA, null));
    }

    @Test
    void filtrar_solicitante_soloSusTickets() {
        service.filtrar(3L, null, null, null);

        verify(tickets).filtrar(new FiltroTickets(3L, false, false, null, null, null));
    }

    @Test
    void filtrar_tecnicoIdInvalido_noConsultaRepositorio() {
        assertThrows(IllegalArgumentException.class, () -> service.filtrar(3L, null, null, 0L));

        verify(tickets, never()).filtrar(any());
    }
}
