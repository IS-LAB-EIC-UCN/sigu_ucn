package cl.ucn.app.service.soporte;

import cl.ucn.app.repository.UsuarioRepository;
import cl.ucn.app.repository.soporte.CategoriaRepository;
import cl.ucn.app.model.soporte.Categoria;
import cl.ucn.app.model.soporte.ComentarioDetalle;
import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.model.soporte.PrioridadTicket;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import cl.ucn.app.repository.soporte.PermisosSoporteRepository;
import cl.ucn.app.repository.soporte.TicketRepository;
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
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private PermisosSoporteRepository permisosRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    private TicketService service;

    @BeforeEach
    void setUp() {
        service = new TicketService(ticketRepository, usuarioRepository, permisosRepository, categoriaRepository);
    }

    @Test
    void clasificarTicket_noTecnico_noLlamaRepositorio() {
        when(permisosRepository.esTecnico(3L)).thenReturn(false);
        assertThrows(SecurityException.class, () -> service.clasificarTicket(1L, 2L, 3L));
        verify(ticketRepository, never()).clasificarTicket(any(), any(), any());
    }

    @Test
    void clasificarTicket_categoriaInvalida_noLlamaRepositorio() {
        when(permisosRepository.esTecnico(4L)).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> service.clasificarTicket(1L, null, 4L));
        verify(ticketRepository, never()).clasificarTicket(any(), any(), any());
    }

    @Test
    void clasificarTicket_datosValidos_delegaEnRepositorio() {
        when(permisosRepository.esTecnico(4L)).thenReturn(true);
        service.clasificarTicket(1L, 2L, 4L);
        verify(ticketRepository).clasificarTicket(1L, 2L, 4L);
    }

    @Test
    void listarCategorias_tecnicoActivo_retornaCatalogo() {
        when(permisosRepository.esTecnico(4L)).thenReturn(true);
        List<Categoria> categorias = List.of(new Categoria("Software", null));
        when(categoriaRepository.listar()).thenReturn(categorias);
        assertEquals(categorias, service.listarCategorias(4L));
    }

    @Test
    void definirPrioridad_noTecnico_noLlamaRepositorio() {
        when(permisosRepository.esTecnico(3L)).thenReturn(false);
        assertThrows(SecurityException.class,
                () -> service.definirPrioridad(1L, PrioridadTicket.ALTA, 3L));
        verify(ticketRepository, never()).definirPrioridad(any(), any(), any());
    }

    @Test
    void definirPrioridad_idInvalido_noLlamaRepositorio() {
        when(permisosRepository.esTecnico(4L)).thenReturn(true);
        assertThrows(IllegalArgumentException.class,
                () -> service.definirPrioridad(0L, PrioridadTicket.ALTA, 4L));
        verify(ticketRepository, never()).definirPrioridad(any(), any(), any());
    }

    @Test
    void definirPrioridad_nula_noLlamaRepositorio() {
        when(permisosRepository.esTecnico(4L)).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> service.definirPrioridad(1L, null, 4L));
        verify(ticketRepository, never()).definirPrioridad(any(), any(), any());
    }

    @Test
    void definirPrioridad_datosValidos_delegaEnRepositorio() {
        when(permisosRepository.esTecnico(4L)).thenReturn(true);
        service.definirPrioridad(1L, PrioridadTicket.ALTA, 4L);
        verify(ticketRepository).definirPrioridad(1L, PrioridadTicket.ALTA, 4L);
    }

    @Test
    void crearTicket_sinTitulo_lanzaExcepcionYNoGuarda() {
        assertThrows(IllegalArgumentException.class, () -> service.crearTicket("  ", "desc", 3L));

        verify(ticketRepository, never()).guardar(any());
    }

    @Test
    void asignarTecnico_usuarioNoAdministrador_lanzaSecurityException() {
        when(permisosRepository.esAdministrador(3L)).thenReturn(false);

        assertThrows(SecurityException.class, () -> service.asignarTecnico(1L, 4L, 3L));
    }

    @Test
    void asignarTecnico_destinoSinRolTecnico_lanzaExcepcion() {
        when(permisosRepository.esAdministrador(1L)).thenReturn(true);
        when(permisosRepository.esTecnico(3L)).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> service.asignarTecnico(1L, 3L, 1L));

        verify(ticketRepository, never()).asignarTecnico(any(), any(), any());
    }

    @Test
    void cerrarTicket_resolucionEnBlanco_lanzaExcepcionYNoLlamaRepositorio() {
        when(permisosRepository.esTecnico(4L)).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> service.cerrarTicket(1L, 4L, "   "));

        verify(ticketRepository, never()).cerrarTicket(any(), any(), any());
    }
    @Test
    void agregarComentario_contenidoInvalido_noLlamaRepositorio() {
        for (String texto : new String[]{null, "  ", "a".repeat(2001)}) {
            assertThrows(IllegalArgumentException.class, () -> service.agregarComentario(1L, texto, 3L));
        }
        verify(ticketRepository, never()).agregarComentario(any(), any(), any());
    }

    @Test
    void agregarComentario_idInvalido_noLlamaRepositorio() {
        assertThrows(IllegalArgumentException.class, () -> service.agregarComentario(0L, "Texto", 3L));
        assertThrows(IllegalArgumentException.class, () -> service.agregarComentario(1L, "Texto", null));
        verify(ticketRepository, never()).agregarComentario(any(), any(), any());
    }

    @Test
    void agregarComentario_valido_delegaConIdentidadYContenidoLimpio() {
        ComentarioDetalle detalle = new ComentarioDetalle(1L, "Estudiante", "Texto", "2026-12-10T10:00:00");
        when(ticketRepository.agregarComentario(1L, "Texto", 3L)).thenReturn(detalle);
        assertEquals(detalle, service.agregarComentario(1L, "  Texto  ", 3L));
    }

    @Test
    void listarComentarios_delegaConIdentidadDelUsuario() {
        List<ComentarioDetalle> comentarios = List.of(new ComentarioDetalle(1L, "Autor", "Texto", "2026-12-10T10:00:00"));
        when(ticketRepository.listarComentarios(1L, 3L)).thenReturn(comentarios);
        assertEquals(comentarios, service.listarComentarios(1L, 3L));
    }

    @Test
    void listarTicketsParaComentarios_delegaConIdentidadDelUsuario() {
        List<Ticket> tickets = List.of(new Ticket());
        when(ticketRepository.listarTicketsParaComentarios(3L)).thenReturn(tickets);
        assertEquals(tickets, service.listarTicketsParaComentarios(3L));
    }
}