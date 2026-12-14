package cl.ucn.app.service.soporte;

import cl.ucn.app.repository.soporte.AsignacionRepository;
import cl.ucn.app.repository.soporte.PermisosSoporteRepository;
import cl.ucn.app.repository.soporte.TecnicoRepository;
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
class AsignacionServiceTest {

    @Mock
    private AsignacionRepository tickets;
    @Mock
    private TecnicoRepository tecnicos;
    @Mock
    private PermisosSoporteRepository permisos;

    private AsignacionService service;

    @BeforeEach
    void setUp() {
        service = new AsignacionService(tickets, tecnicos, new AutorizacionSoporte(permisos));
    }

    @Test
    void asignarTecnico_usuarioNoAdministrador_lanzaSecurityException() {
        when(permisos.esAdministrador(3L)).thenReturn(false);

        assertThrows(SecurityException.class, () -> service.asignarTecnico(1L, 4L, 3L));

        verify(tickets, never()).asignarTecnico(any(), any(), any());
    }

    @Test
    void asignarTecnico_destinoSinRolTecnico_lanzaExcepcion() {
        when(permisos.esAdministrador(1L)).thenReturn(true);
        when(permisos.esTecnico(3L)).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> service.asignarTecnico(1L, 3L, 1L));

        verify(tickets, never()).asignarTecnico(any(), any(), any());
    }
}
