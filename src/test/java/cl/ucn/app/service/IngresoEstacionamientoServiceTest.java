
package cl.ucn.app.service;

import cl.ucn.app.model.*;
import cl.ucn.app.repository.OcupacionEstacionamientoRepository;
import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.*;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class IngresoEstacionamientoServiceTest {

    private static final LocalDateTime AHORA =
            LocalDateTime.of(2030, 1, 1, 10, 0);

    private OcupacionEstacionamientoRepository repo;
    private EntityManager em;
    private IngresoEstacionamientoService service;

    private Vehiculo vehiculo;
    private Usuario propietario;
    private Usuario encargado;
    private Estacionamiento espacio;

    @BeforeEach
    void preparar() {

        repo = mock(OcupacionEstacionamientoRepository.class);
        em = mock(EntityManager.class);

        doAnswer(inv -> {
            Function<EntityManager, ?> operacion = inv.getArgument(0);
            return operacion.apply(em);
        }).when(repo).enTransaccion(any());

        encargado = new Usuario(
                "Encargado", "encargado@test.cl",
                "test", true, new Rol("ENCARGADO_ESTACIONAMIENTO"));

        propietario = mock(Usuario.class);

        when(propietario.getId()).thenReturn(2L);
        when(propietario.getActivo()).thenReturn(true);
        when(propietario.getRol()).thenReturn(new Rol("ESTUDIANTE"));

        vehiculo = mock(Vehiculo.class);

        when(vehiculo.getId()).thenReturn(3L);
        when(vehiculo.getPatente()).thenReturn("ABCD12");
        when(vehiculo.getPropietario()).thenReturn(propietario);

        espacio = mock(Estacionamiento.class);

        when(espacio.getId()).thenReturn(4L);
        when(espacio.getCodigo()).thenReturn("C01");
        when(espacio.getHabilitado()).thenReturn(true);
        when(espacio.getTipo()).thenReturn(TipoEstacionamiento.COMUN);

        when(repo.buscarUsuarioConRol(em, 1L)).thenReturn(encargado);
        when(repo.buscarPorPatente(em, "ABCD12")).thenReturn(vehiculo);
        when(repo.bloquearEspacio(em, 4L)).thenReturn(espacio);

        var zona = ZoneId.of("America/Santiago");

        service = new IngresoEstacionamientoService(
                repo, Clock.fixed(AHORA.atZone(zona).toInstant(), zona));
    }

    @Test
    void registraUnaReservaVigente() {

        prepararReserva();

        var resultado = service.registrarIngreso(
                1L, " abcd12 ", null);

        assertEquals("C01", resultado.codigoEstacionamiento());
        assertEquals(AHORA, resultado.fechaHoraIngreso());
        assertFalse(resultado.excepcional());

        verify(repo).guardarOcupacion(eq(em),
                argThat(o -> o.estaActiva()
                        && o.getReserva() != null
                        && o.getAutorizacion() == null
                        && o.getRegistradoPor() == encargado));
    }

    @Test
    void rechazaSiNoExisteReservaOYaVencioDuranteBloqueo() {

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarIngreso(1L, "ABCD12", null));

        when(repo.buscarEspacioReservaVigente(em, 3L, AHORA))
                .thenReturn(4L);

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarIngreso(1L, "ABCD12", null));

        verify(repo, never()).guardarOcupacion(any(), any());
    }

    @Test
    void rechazaOcupacionActiva() {

        prepararReserva();

        when(repo.existeOcupacionActivaPorVehiculo(em, 3L))
                .thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarIngreso(1L, "ABCD12", null));

        when(repo.existeOcupacionActivaPorVehiculo(em, 3L))
                .thenReturn(false);

        when(repo.existeOcupacionActivaPorEspacio(em, 4L))
                .thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarIngreso(1L, "ABCD12", null));

        verify(repo, never()).guardarOcupacion(any(), any());
    }

    @Test
    void registraAutorizacionSeparadamenteConMotivoYVigencia() {

        when(repo.buscarEspacioPorCodigo(em, "C01"))
                .thenReturn(4L);

        var resultado = service.autorizarIngreso(
                1L, "ABCD12", "c01", " Visita ");

        assertEquals(AHORA.plusMinutes(30), resultado.vencimiento());

        verify(repo).guardarAutorizacion(eq(em),
                argThat(a -> "Visita".equals(a.getMotivo())
                        && a.getAutorizadoPor() == encargado
                        && a.getVehiculo() == vehiculo
                        && a.getEstacionamiento() == espacio));

        verify(repo, never()).guardarOcupacion(any(), any());
    }

    @Test
    void autorizaIngresoExcepcionalSoloSiNoHayConflictos() {

        when(repo.buscarEspacioAutorizacion(em, 9L, 3L))
                .thenReturn(4L);

        var autorizacion = new AutorizacionIngreso(
                vehiculo, espacio, encargado,
                AHORA.minusMinutes(1),
                AHORA.plusMinutes(29), "Visita");

        when(repo.buscarAutorizacion(em, 9L))
                .thenReturn(autorizacion);

        when(repo.existeReservaEnConflicto(em, 3L, 4L, AHORA))
                .thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarIngreso(1L, "ABCD12", 9L));

        when(repo.existeReservaEnConflicto(em, 3L, 4L, AHORA))
                .thenReturn(false);

        assertTrue(service.registrarIngreso(
                1L, "ABCD12", 9L).excepcional());

        verify(repo).guardarOcupacion(eq(em),
                argThat(o -> o.getAutorizacion() == autorizacion
                        && o.getReserva() == null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "DOCENTE", "ESTUDIANTE"})
    void rolNoAutorizadoNoPuedeRegistrar(String rol) {

        encargado.setRol(new Rol(rol));

        assertThrows(
                IngresoEstacionamientoService.AccesoDenegadoException.class,
                () -> service.registrarIngreso(1L, "ABCD12", null));

        verify(repo, never()).buscarPorPatente(any(), any());
    }

    @Test
    void propietarioInactivoOExclusividadDocenteImpideIngreso() {

        prepararReserva();

        when(propietario.getActivo()).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarIngreso(1L, "ABCD12", null));

        when(propietario.getActivo()).thenReturn(true);
        when(espacio.getTipo()).thenReturn(TipoEstacionamiento.DOCENTES);

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarIngreso(1L, "ABCD12", null));

        verify(repo, never()).guardarOcupacion(any(), any());
    }

    private void prepararReserva() {

        when(repo.buscarEspacioReservaVigente(em, 3L, AHORA))
                .thenReturn(4L);

        when(repo.buscarReservaVigente(em, 3L, AHORA))
                .thenReturn(new ReservaEstacionamiento(
                        AHORA.minusMinutes(1),
                        AHORA.plusHours(1),
                        "APROBADA",
                        propietario, vehiculo, espacio));
    }
}
