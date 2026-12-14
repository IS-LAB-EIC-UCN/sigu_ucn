package cl.ucn.app.service.soporte;

import cl.ucn.app.repository.soporte.PermisosSoporteRepository;
import cl.ucn.app.repository.soporte.ResolucionRepository;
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
class ResolucionServiceTest {

    @Mock
    private ResolucionRepository tickets;
    @Mock
    private PermisosSoporteRepository permisos;

    private ResolucionService service;

    @BeforeEach
    void setUp() {
        service = new ResolucionService(tickets, new AutorizacionSoporte(permisos));
    }

    @Test
    void cerrarTicket_resolucionEnBlanco_lanzaExcepcionYNoLlamaRepositorio() {
        when(permisos.esTecnico(4L)).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> service.cerrarTicket(1L, 4L, "   "));

        verify(tickets, never()).cerrarTicket(any(), any(), any());
    }

    @Test
    void iniciarResolucion_noTecnico_lanzaSecurityExceptionYNoLlamaRepositorio() {
        when(permisos.esTecnico(3L)).thenReturn(false);

        assertThrows(SecurityException.class, () -> service.iniciarResolucion(1L, 3L));

        verify(tickets, never()).iniciarResolucion(any(), any());
    }
}
