package cl.ucn.app.service.soporte;

import cl.ucn.app.model.Rol;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.repository.soporte.RegistroUsuarioRepository;
import cl.ucn.app.repository.soporte.PermisosSoporteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegistroUsuarioServiceTest {

    @Mock
    private RegistroUsuarioRepository usuarios;
    @Mock
    private PermisosSoporteRepository permisos;

    private RegistroUsuarioService service;

    @BeforeEach
    void setUp() {
        service = new RegistroUsuarioService(usuarios, new AutorizacionSoporte(permisos));
    }

    @Test
    void registrar_porNoAdministrador_lanzaSecurityExceptionYNoGuarda() {
        when(permisos.esAdministrador(7L)).thenReturn(false);

        assertThrows(SecurityException.class, () -> service.registrar(
                7L, "12345678-5", "Ana", "ana@sigu.cl", "clave123", "TECNICO"));

        verify(usuarios, never()).guardar(any());
    }

    @Test
    void registrar_rutOCorreoDuplicado_rechazaYNoGuarda() {
        when(permisos.esAdministrador(1L)).thenReturn(true);
        when(usuarios.existeRutOCorreo("12345678-5", "ana@sigu.cl")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> service.registrar(
                1L, "12.345.678-5", "Ana", "ana@sigu.cl", "clave123", "TECNICO"));

        verify(usuarios, never()).guardar(any());
    }

    @Test
    void registrar_rutConDigitoVerificadorIncorrecto_rechazaYNoGuarda() {
        when(permisos.esAdministrador(1L)).thenReturn(true);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> service.registrar(
                1L, "12.345.678-0", "Ana", "ana@sigu.cl", "clave123", "TECNICO"));
        assertTrue(error.getMessage().contains("dígito verificador"));

        verify(usuarios, never()).guardar(any());
    }

    @Test
    void registrar_datosValidos_normalizaRutYCorreoYGuarda() {
        when(permisos.esAdministrador(1L)).thenReturn(true);
        when(usuarios.existeRutOCorreo("12345670-K", "ana@sigu.cl")).thenReturn(false);
        when(usuarios.buscarRol("TECNICO")).thenReturn(new Rol("TECNICO"));

        service.registrar(1L, " 12.345.670-k ", " Ana ", "ANA@sigu.cl", "clave123", "tecnico");

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).guardar(guardado.capture());
        assertEquals("12345670-K", guardado.getValue().getRut());
        assertEquals("ana@sigu.cl", guardado.getValue().getCorreo());
        assertEquals("TECNICO", guardado.getValue().getRol().getNombre());
    }
}
