package cl.ucn.app.service;

import cl.ucn.app.model.*;
import cl.ucn.app.repository.OcupacionEstacionamientoRepository;
import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.*;
import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * HU-07-07: pruebas de salida sin ingreso, salida duplicada,
 * cálculo de duración y liberación del espacio.
 */
class SalidaEstacionamientoServiceTest {

    private static final LocalDateTime AHORA =
            LocalDateTime.of(2030, 1, 1, 12, 15);

    private OcupacionEstacionamientoRepository repo;
    private EntityManager em;
    private SalidaEstacionamientoService service;

    private Usuario encargado;
    private Usuario propietario;
    private Vehiculo vehiculo;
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

        vehiculo = mock(Vehiculo.class);
        when(vehiculo.getId()).thenReturn(3L);
        when(vehiculo.getPatente()).thenReturn("ABCD12");
        when(vehiculo.getPropietario()).thenReturn(propietario);

        espacio = mock(Estacionamiento.class);
        when(espacio.getId()).thenReturn(4L);
        when(espacio.getCodigo()).thenReturn("C01");

        when(repo.buscarUsuarioConRol(em, 1L)).thenReturn(encargado);
        when(repo.buscarPorPatente(em, "ABCD12")).thenReturn(vehiculo);

        var zona = ZoneId.of("America/Santiago");

        service = new SalidaEstacionamientoService(
                repo, Clock.fixed(AHORA.atZone(zona).toInstant(), zona));
    }

    // ---------- HU-07-01: salida sin ingreso ----------

    @Test
    void rechazaSalidaSiElVehiculoNoTieneIngresoActivo() {

        when(repo.buscarOcupacionActivaPorVehiculo(em, 3L))
                .thenReturn(null);

        var error = assertThrows(IllegalArgumentException.class,
                () -> service.registrarSalida(1L, "ABCD12"));

        assertTrue(error.getMessage().contains("no tiene un ingreso activo"));
        verify(repo, never()).guardarSalida(any(), any());
    }

    @Test
    void rechazaPatenteInvalidaONoRegistrada() {

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarSalida(1L, "123"));

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarSalida(1L, "ZZZZ99"));

        verify(repo, never()).guardarSalida(any(), any());
    }

    // ---------- HU-07-02: hora real, una sola vez, no anterior al ingreso ----------

    @Test
    void registraLaHoraRealDeSalidaYNormalizaPatente() {

        var ocupacion = ocupacionConReserva(
                AHORA.minusHours(2), AHORA.plusHours(1));

        var resultado = service.registrarSalida(1L, " abcd12 ");

        assertEquals(AHORA, resultado.fechaHoraSalida());
        assertEquals(AHORA, ocupacion.getFechaHoraSalida());
        assertFalse(ocupacion.estaActiva());

        verify(repo).bloquearVehiculo(em, vehiculo);
        verify(repo).guardarSalida(em, ocupacion);
    }

    @Test
    void rechazaSalidaDuplicada() {

        var ocupacion = ocupacionConReserva(
                AHORA.minusHours(1), AHORA.plusHours(1));

        service.registrarSalida(1L, "ABCD12");

        // Ya cerrada: la búsqueda de ocupación activa ya no la devuelve.
        when(repo.buscarOcupacionActivaPorVehiculo(em, 3L))
                .thenReturn(null);

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarSalida(1L, "ABCD12"));

        verify(repo, times(1)).guardarSalida(em, ocupacion);
    }

    @Test
    void laOcupacionNoPermiteRegistrarSalidaDosVeces() {

        var ocupacion = new OcupacionEstacionamiento(
                vehiculo, espacio, encargado, null, null,
                AHORA.minusHours(1));

        ocupacion.registrarSalida(AHORA);

        assertThrows(IllegalArgumentException.class,
                () -> ocupacion.registrarSalida(AHORA.plusMinutes(5)));

        assertEquals(AHORA, ocupacion.getFechaHoraSalida());
    }

    @Test
    void rechazaSalidaAnteriorAlIngreso() {

        // Ingreso registrado "en el futuro" respecto al reloj del sistema.
        ocupacionConReserva(AHORA.plusMinutes(10), AHORA.plusHours(2));

        var error = assertThrows(IllegalArgumentException.class,
                () -> service.registrarSalida(1L, "ABCD12"));

        assertTrue(error.getMessage().contains("anterior"));
        verify(repo, never()).guardarSalida(any(), any());
    }

    // ---------- HU-07-03: duración real, no el horario reservado ----------

    @Test
    void calculaDuracionRealYNoLaDeLaReserva() {

        // Reserva de 4 horas, pero el vehículo estuvo 2 h 15 min.
        var ingreso = AHORA.minusHours(2).minusMinutes(15);
        ocupacionConReserva(ingreso, ingreso.plusHours(4));

        var resultado = service.registrarSalida(1L, "ABCD12");

        assertEquals(135, resultado.minutosUso());
        assertEquals(ingreso, resultado.fechaHoraIngreso());
        assertEquals("2 h 15 min",
                SalidaEstacionamientoService.formatearMinutos(resultado.minutosUso()));
    }

    // ---------- HU-07-04: liberación y sobretiempo ----------

    @Test
    void liberaElEspacioSinModificarLaReserva() {

        var ocupacion = ocupacionConReserva(
                AHORA.minusHours(1), AHORA.plusHours(1));
        var reserva = ocupacion.getReserva();

        var resultado = service.registrarSalida(1L, "ABCD12");

        assertEquals("C01", resultado.codigoEstacionamiento());
        assertFalse(ocupacion.estaActiva());
        assertEquals("APROBADA", reserva.getEstado());
        assertFalse(resultado.conSobretiempo());
        assertFalse(resultado.afectoOtraReserva());
    }

    @Test
    void informaSobretiempoYReservaAfectada() {

        // La reserva terminó hace 40 minutos.
        ocupacionConReserva(AHORA.minusHours(3), AHORA.minusMinutes(40));

        when(repo.buscarInicioReservaAfectada(
                eq(em), eq(4L), any(), eq(AHORA.minusHours(3)), eq(AHORA)))
                .thenReturn(AHORA.minusMinutes(30));

        var resultado = service.registrarSalida(1L, "ABCD12");

        assertTrue(resultado.conSobretiempo());
        assertEquals(40, resultado.minutosSobretiempo());
        assertTrue(resultado.afectoOtraReserva());
        assertEquals(AHORA.minusMinutes(30), resultado.inicioReservaAfectada());
    }

    @Test
    void ingresoPorAutorizacionNoTieneSobretiempoDeReserva() {

        var ocupacion = new OcupacionEstacionamiento(
                vehiculo, espacio, encargado, null,
                mock(AutorizacionIngreso.class), AHORA.minusMinutes(50));

        when(repo.buscarOcupacionActivaPorVehiculo(em, 3L))
                .thenReturn(ocupacion);

        var resultado = service.registrarSalida(1L, "ABCD12");

        assertEquals(50, resultado.minutosUso());
        assertFalse(resultado.conSobretiempo());
    }

    // ---------- Permisos ----------

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "DOCENTE", "ESTUDIANTE"})
    void rolNoAutorizadoNoPuedeRegistrarSalida(String rol) {

        encargado.setRol(new Rol(rol));

        assertThrows(
                IngresoEstacionamientoService.AccesoDenegadoException.class,
                () -> service.registrarSalida(1L, "ABCD12"));

        verify(repo, never()).buscarPorPatente(any(), any());
        verify(repo, never()).guardarSalida(any(), any());
    }

    @Test
    void listaOcupacionesActivasConTiempoTranscurrido() {

        var ocupacion = new OcupacionEstacionamiento(
                vehiculo, espacio, encargado, null, null,
                AHORA.minusMinutes(75));

        when(repo.listarOcupacionesActivas(em))
                .thenReturn(List.of(ocupacion));

        var lista = service.listarOcupacionesActivas(1L);

        assertEquals(1, lista.size());
        assertEquals("ABCD12", lista.get(0).patente());
        assertEquals("C01", lista.get(0).codigoEstacionamiento());
        assertEquals(75, lista.get(0).minutosTranscurridos());
    }

    private OcupacionEstacionamiento ocupacionConReserva(
            LocalDateTime ingreso, LocalDateTime finReserva) {

        var reserva = new ReservaEstacionamiento(
                ingreso, finReserva, "APROBADA",
                propietario, vehiculo, espacio);

        var ocupacion = new OcupacionEstacionamiento(
                vehiculo, espacio, encargado, reserva, null, ingreso);

        when(repo.buscarOcupacionActivaPorVehiculo(em, 3L))
                .thenReturn(ocupacion);

        return ocupacion;
    }
}
