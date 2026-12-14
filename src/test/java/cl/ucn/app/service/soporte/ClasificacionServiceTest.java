package cl.ucn.app.service.soporte;

import cl.ucn.app.model.soporte.Categoria;
import cl.ucn.app.model.soporte.PrioridadTicket;
import cl.ucn.app.repository.soporte.CategoriaRepository;
import cl.ucn.app.repository.soporte.ClasificacionRepository;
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
class ClasificacionServiceTest {

    @Mock
    private ClasificacionRepository tickets;
    @Mock
    private CategoriaRepository categoriaRepository;
    @Mock
    private PermisosSoporteRepository permisos;

    private ClasificacionService service;

    @BeforeEach
    void setUp() {
        service = new ClasificacionService(tickets, categoriaRepository, new AutorizacionSoporte(permisos));
    }

    @Test
    void clasificarTicket_noTecnico_noLlamaRepositorio() {
        when(permisos.esTecnico(3L)).thenReturn(false);
        assertThrows(SecurityException.class, () -> service.clasificarTicket(1L, 2L, 3L));
        verify(tickets, never()).clasificarTicket(any(), any(), any());
    }

    @Test
    void clasificarTicket_categoriaInvalida_noLlamaRepositorio() {
        when(permisos.esTecnico(4L)).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> service.clasificarTicket(1L, null, 4L));
        verify(tickets, never()).clasificarTicket(any(), any(), any());
    }

    @Test
    void clasificarTicket_datosValidos_delegaEnRepositorio() {
        when(permisos.esTecnico(4L)).thenReturn(true);
        service.clasificarTicket(1L, 2L, 4L);
        verify(tickets).clasificarTicket(1L, 2L, 4L);
    }

    @Test
    void listarCategorias_tecnicoActivo_retornaCatalogo() {
        when(permisos.esTecnico(4L)).thenReturn(true);
        List<Categoria> categorias = List.of(new Categoria("Software", null));
        when(categoriaRepository.listar()).thenReturn(categorias);
        assertEquals(categorias, service.listarCategorias(4L));
    }

    @Test
    void definirPrioridad_noTecnico_noLlamaRepositorio() {
        when(permisos.esTecnico(3L)).thenReturn(false);
        assertThrows(SecurityException.class,
                () -> service.definirPrioridad(1L, PrioridadTicket.ALTA, 3L));
        verify(tickets, never()).definirPrioridad(any(), any(), any());
    }

    @Test
    void definirPrioridad_idInvalido_noLlamaRepositorio() {
        when(permisos.esTecnico(4L)).thenReturn(true);
        assertThrows(IllegalArgumentException.class,
                () -> service.definirPrioridad(0L, PrioridadTicket.ALTA, 4L));
        verify(tickets, never()).definirPrioridad(any(), any(), any());
    }

    @Test
    void definirPrioridad_nula_noLlamaRepositorio() {
        when(permisos.esTecnico(4L)).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> service.definirPrioridad(1L, null, 4L));
        verify(tickets, never()).definirPrioridad(any(), any(), any());
    }

    @Test
    void definirPrioridad_datosValidos_delegaEnRepositorio() {
        when(permisos.esTecnico(4L)).thenReturn(true);
        service.definirPrioridad(1L, PrioridadTicket.ALTA, 4L);
        verify(tickets).definirPrioridad(1L, PrioridadTicket.ALTA, 4L);
    }
}
