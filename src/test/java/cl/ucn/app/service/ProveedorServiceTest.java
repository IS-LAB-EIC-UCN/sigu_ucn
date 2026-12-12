package cl.ucn.app.service;

import cl.ucn.app.dto.NuevoProveedorDTO;
import cl.ucn.app.exception.ReglaNegocioException;
import cl.ucn.app.model.Proveedor;
import cl.ucn.app.repository.ProveedorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProveedorServiceTest {
    @Mock ProveedorRepository repositorio;

    @Test
    void registraNormalizadoConContacto() {
        Proveedor p = new ProveedorService(repositorio).registrar(new NuevoProveedorDTO(
                " prov-01 ", " Laboratorio Sur ", " +56 9 1234 5678 ", " ventas@sur.cl ", " Calle 1 "));
        assertEquals("PROV-01", p.getIdentificador());
        assertEquals("Laboratorio Sur", p.getNombre());
        assertEquals("ventas@sur.cl", p.getCorreo());
        assertEquals("+56 9 1234 5678", p.getTelefono());
        assertEquals("Calle 1", p.getDireccion());
        verify(repositorio).guardar(p);
    }

    @Test
    void permiteContactoOpcional() {
        Proveedor p = new ProveedorService(repositorio).registrar(
                new NuevoProveedorDTO("ID-2", "Proveedor", " ", null, ""));
        assertNull(p.getTelefono());
        assertNull(p.getCorreo());
        assertNull(p.getDireccion());
        verify(repositorio).guardar(p);
    }

    @ParameterizedTest
    @NullSource @EmptySource @ValueSource(strings = {"   "})
    void rechazaIdentificadorONombreVacio(String valor) {
        ProveedorService servicio = new ProveedorService(repositorio);
        assertThrows(ReglaNegocioException.class, () -> servicio.registrar(
                new NuevoProveedorDTO(valor, "Proveedor", null, null, null)));
        assertThrows(ReglaNegocioException.class, () -> servicio.registrar(
                new NuevoProveedorDTO("ID-1", valor, null, null, null)));
        verifyNoInteractions(repositorio);
    }

    @Test
    void rechazaDuplicadoSinGuardar() {
        when(repositorio.existeIdentificador("ID-1")).thenReturn(true);
        assertThrows(ReglaNegocioException.class, () -> new ProveedorService(repositorio).registrar(
                new NuevoProveedorDTO(" id-1 ", "Otro nombre", null, null, null)));
        verify(repositorio, never()).guardar(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"sin-arroba", "a@", "a b@dominio.cl", "a@@dominio.cl"})
    void rechazaCorreoInvalido(String correo) {
        assertThrows(ReglaNegocioException.class, () -> new ProveedorService(repositorio).registrar(
                new NuevoProveedorDTO("ID-1", "Proveedor", null, correo, null)));
        verifyNoInteractions(repositorio);
    }

    @Test
    void rechazaTelefonoInvalido() {
        assertThrows(ReglaNegocioException.class, () -> new ProveedorService(repositorio).registrar(
                new NuevoProveedorDTO("ID-1", "Proveedor", "llamar mañana", null, null)));
        verifyNoInteractions(repositorio);
    }

    @Test
    void respetaLongitudesDelEsquema() {
        ProveedorService servicio = new ProveedorService(repositorio);
        NuevoProveedorDTO[] invalidos = {
                new NuevoProveedorDTO("x".repeat(21), "Nombre", null, null, null),
                new NuevoProveedorDTO("ß".repeat(11), "Nombre", null, null, null),
                new NuevoProveedorDTO("ID", "x".repeat(121), null, null, null),
                new NuevoProveedorDTO("ID", "Nombre", "1".repeat(31), null, null),
                new NuevoProveedorDTO("ID", "Nombre", null, "x".repeat(121), null),
                new NuevoProveedorDTO("ID", "Nombre", null, null, "x".repeat(201))};
        for (NuevoProveedorDTO datos : invalidos) {
            assertThrows(ReglaNegocioException.class, () -> servicio.registrar(datos));
        }
        verifyNoInteractions(repositorio);
    }
}
