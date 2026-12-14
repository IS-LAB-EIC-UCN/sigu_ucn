package cl.ucn.app.service.soporte;

import cl.ucn.app.model.Rol;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.model.soporte.EstadoTicket;
import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.repository.soporte.BuscadorUsuarios;
import cl.ucn.app.repository.soporte.CreacionTicketRepository;
import cl.ucn.app.repository.soporte.PermisosSoporteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreacionTicketServiceTest {

    @Mock
    private CreacionTicketRepository tickets;
    @Mock
    private BuscadorUsuarios usuarios;
    @Mock
    private PermisosSoporteRepository permisos;

    private CreacionTicketService service;

    @BeforeEach
    void setUp() {
        service = new CreacionTicketService(tickets, usuarios, new AutorizacionSoporte(permisos));
    }

    @Test
    void crearTicket_usuarioTecnico_lanzaSecurityExceptionYNoGuarda() {
        Usuario tecnico = new Usuario("Tecnico", "tecnico@sigu.cl", "clave", true, new Rol("TECNICO"));
        when(usuarios.buscarPorId(4L)).thenReturn(tecnico);
        when(permisos.esTecnico(4L)).thenReturn(true);

        assertThrows(SecurityException.class, () -> service.crearTicket("Titulo", "Descripcion", 4L));

        verify(tickets, never()).guardar(any());
    }

    @Test
    void crearTicket_administrador_quedaComoSolicitante() {
        Usuario admin = new Usuario("Admin", "admin@sigu.cl", "clave", true, new Rol("ADMIN"));
        when(usuarios.buscarPorId(1L)).thenReturn(admin);
        when(permisos.esTecnico(1L)).thenReturn(false);
        when(tickets.guardar(any())).thenAnswer(invocacion -> invocacion.getArgument(0));

        Ticket ticket = service.crearTicket("Equipo lento", "Mi equipo tarda en iniciar", 1L);

        assertEquals(admin, ticket.getUsuario());
        assertEquals(EstadoTicket.CREADO, ticket.getEstado());
    }

    @Test
    void crearTicket_sinTitulo_lanzaExcepcionYNoGuarda() {
        assertThrows(IllegalArgumentException.class, () -> service.crearTicket("  ", "desc", 3L));

        verify(tickets, never()).guardar(any());
    }
}
