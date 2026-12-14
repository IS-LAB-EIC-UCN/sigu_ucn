package cl.ucn.app.service;

import cl.ucn.app.dto.RegistroForm;
import cl.ucn.app.model.Rol;
import cl.ucn.app.model.Estudiante;
import cl.ucn.app.repository.RegistroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistroServiceTest {

    @Mock
    private RegistroRepository repository;

    private RegistroService service;

    @BeforeEach
    void setUp() {
        service = new RegistroService(repository);
    }

    @Test
    void rechazaCorreoDuplicado() {
        when(repository.existeUsuarioConCorreo("nuevo@alumnos.ucn.cl")).thenReturn(true);

        TutoriaValidacionException error = assertThrows(TutoriaValidacionException.class,
                () -> service.registrar(formulario()));

        assertEquals("correo", error.getCampo());
        verify(repository, never()).guardar(any(), any());
    }

    @Test
    void rechazaContrasenaDebil() {
        RegistroForm form = new RegistroForm(
                "Nuevo Estudiante", "nuevo@alumnos.ucn.cl", "Ingeniería", "1", "corta", "corta");

        TutoriaValidacionException error = assertThrows(TutoriaValidacionException.class,
                () -> service.registrar(form));

        assertEquals("password", error.getCampo());
        verifyNoInteractions(repository);
    }

    @Test
    void rechazaClaveCompuestaSoloDeEspacios() {
        RegistroForm form = new RegistroForm("Alumno", "nuevo@alumnos.ucn.cl", "Ingeniería", "1",
                "        ", "        ");
        assertThrows(TutoriaValidacionException.class, () -> service.registrar(form));
        verifyNoInteractions(repository);
    }

    @Test
    void noVinculaFichasPreviasSoloPorConocerElCorreo() {
        Estudiante ficha = FakesTutorias.estudiante(5L, "nuevo@alumnos.ucn.cl");
        ficha.setUsuario(null);
        when(repository.buscarEstudiante(ficha.getCorreo())).thenReturn(Optional.of(ficha));
        TutoriaValidacionException error = assertThrows(TutoriaValidacionException.class,
                () -> service.registrar(formulario()));
        assertTrue(error.getMessage().contains("administrador"));
        verify(repository, never()).guardar(any(), any());
    }

    @Test
    void vinculaLaFichaSoloConElUltimoCodigoYNoPermiteReutilizarlo() {
        Estudiante ficha = FakesTutorias.estudiante(5L, "nuevo@alumnos.ucn.cl");
        ficha.setUsuario(null);
        when(repository.buscarEstudiante(ficha.getCorreo())).thenReturn(Optional.of(ficha));
        when(repository.buscarRol("ESTUDIANTE")).thenReturn(new Rol("ESTUDIANTE"));

        String anterior = service.emitirCodigo(ficha.getCorreo());
        String vigente = service.emitirCodigo(ficha.getCorreo());
        assertThrows(TutoriaValidacionException.class, () -> service.registrar(formulario(), anterior));
        service.registrar(formulario(), vigente);
        assertThrows(TutoriaValidacionException.class, () -> service.registrar(formulario(), vigente));
        verify(repository).guardar(any(), same(ficha));
    }

    @Test
    void rechazaCodigoDeOtraFichaAunqueElCorreoEsteDisponible() {
        Estudiante ficha = FakesTutorias.estudiante(5L, "otro@alumnos.ucn.cl");
        ficha.setUsuario(null);
        when(repository.buscarEstudiante(ficha.getCorreo())).thenReturn(Optional.of(ficha));
        String codigo = service.emitirCodigo(ficha.getCorreo());

        TutoriaValidacionException error = assertThrows(TutoriaValidacionException.class,
                () -> service.registrar(formulario(), codigo));

        assertEquals("codigo", error.getCampo());
        verify(repository, never()).guardar(any(), any());
    }

    @Test
    void rechazaElCodigoAlCumplirQuinceMinutos() {
        FakesTutorias.RelojDePrueba reloj = new FakesTutorias.RelojDePrueba(Instant.EPOCH);
        service = new RegistroService(repository, reloj);
        Estudiante ficha = FakesTutorias.estudiante(5L, "nuevo@alumnos.ucn.cl");
        ficha.setUsuario(null);
        when(repository.buscarEstudiante(ficha.getCorreo())).thenReturn(Optional.of(ficha));
        String codigo = service.emitirCodigo(ficha.getCorreo());

        reloj.avanzar(Duration.ofMinutes(15));

        assertThrows(TutoriaValidacionException.class, () -> service.registrar(formulario(), codigo));
        verify(repository, never()).guardar(any(), any());
    }

    @Test
    void conservaElCodigoSiFallaElGuardado() {
        Estudiante ficha = FakesTutorias.estudiante(5L, "nuevo@alumnos.ucn.cl");
        ficha.setUsuario(null);
        when(repository.buscarEstudiante(ficha.getCorreo())).thenReturn(Optional.of(ficha));
        when(repository.buscarRol("ESTUDIANTE")).thenReturn(new Rol("ESTUDIANTE"));
        doThrow(new IllegalStateException()).doNothing().when(repository).guardar(any(), same(ficha));
        String codigo = service.emitirCodigo(ficha.getCorreo());

        assertThrows(IllegalStateException.class, () -> service.registrar(formulario(), codigo));
        service.registrar(formulario(), codigo);

        verify(repository, times(2)).guardar(any(), same(ficha));
        assertThrows(TutoriaValidacionException.class, () -> service.registrar(formulario(), codigo));
    }

    @Test
    void registraUsuarioYEstudianteConRolEstudiante() {
        when(repository.buscarRol("ESTUDIANTE")).thenReturn(new Rol("ESTUDIANTE"));

        service.registrar(formulario());

        verify(repository).guardar(argThat(usuario ->
                        usuario.getRol().getNombre().equals("ESTUDIANTE")
                                && usuario.getCorreo().equals("nuevo@alumnos.ucn.cl")
                                && !usuario.getPassword().equals("password1")
                                && ClaveService.verificar("password1", usuario.getPassword())),
                argThat(estudiante ->
                        estudiante.getCorreo().equals("nuevo@alumnos.ucn.cl")
                                && estudiante.getSemestre() == 1));
    }

    @Test
    void generaClavesDistintasYVerificaCuentasAnteriores() {
        String hash = ClaveService.generar("prueba123");
        assertNotEquals(hash, ClaveService.generar("prueba123"));
        assertFalse(ClaveService.verificar("otra", hash));
        assertFalse(ClaveService.verificar(hash, hash));
        assertTrue(ClaveService.verificar("anterior", "anterior"));
        assertFalse(ClaveService.verificar("prueba123", "pbkdf2_sha256$incorrecto"));
    }

    private RegistroForm formulario() {
        return new RegistroForm(
                "Nuevo Estudiante", "nuevo@alumnos.ucn.cl", "Ingeniería", "1",
                "password1", "password1");
    }
}
