package cl.ucn.app.service.soporte;

import cl.ucn.app.model.soporte.ComentarioDetalle;
import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.repository.soporte.ComentarioRepository;
import cl.ucn.app.repository.soporte.PermisosSoporteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ComentarioServiceTest {

    @Mock
    private ComentarioRepository repositorio;
    @Mock
    private PermisosSoporteRepository permisos;

    private ComentarioService service;

    @BeforeEach
    void setUp() {
        service = new ComentarioService(repositorio, new AutorizacionSoporte(permisos));
    }

    @Test
    void agregarComentario_contenidoInvalido_noLlamaRepositorio() {
        for (String texto : new String[]{null, "  ", "a".repeat(2001)}) {
            assertThrows(IllegalArgumentException.class, () -> service.agregarComentario(1L, texto, 3L));
        }
        verify(repositorio, never()).agregarComentario(any(), any(), any());
    }

    @Test
    void agregarComentario_idInvalido_noLlamaRepositorio() {
        assertThrows(IllegalArgumentException.class, () -> service.agregarComentario(0L, "Texto", 3L));
        assertThrows(IllegalArgumentException.class, () -> service.agregarComentario(1L, "Texto", null));
        verify(repositorio, never()).agregarComentario(any(), any(), any());
    }

    @Test
    void agregarComentario_valido_delegaConIdentidadYContenidoLimpio() {
        ComentarioDetalle detalle = new ComentarioDetalle(1L, "Estudiante", "Texto", "2026-12-10T10:00:00");
        when(repositorio.agregarComentario(1L, "Texto", 3L)).thenReturn(detalle);
        assertEquals(detalle, service.agregarComentario(1L, "  Texto  ", 3L));
    }

    @Test
    void listarComentarios_delegaConIdentidadDelUsuario() {
        List<ComentarioDetalle> comentarios = List.of(new ComentarioDetalle(1L, "Autor", "Texto", "2026-12-10T10:00:00"));
        when(repositorio.listarComentarios(1L, 3L)).thenReturn(comentarios);
        assertEquals(comentarios, service.listarComentarios(1L, 3L));
    }

    @Test
    void listarTicketsParaComentarios_delegaConIdentidadDelUsuario() {
        List<Ticket> tickets = List.of(new Ticket());
        when(repositorio.listarTicketsParaComentarios(3L, false)).thenReturn(tickets);
        assertEquals(tickets, service.listarTicketsParaComentarios(3L));
    }

    @Test
    void listarTicketsParaComentarios_tecnico_incluyeTicketsAsignados() {
        when(permisos.esTecnico(4L)).thenReturn(true);
        service.listarTicketsParaComentarios(4L);
        verify(repositorio).listarTicketsParaComentarios(4L, true);
    }
}
