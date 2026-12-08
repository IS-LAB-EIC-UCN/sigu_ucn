
package cl.ucn.app.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import cl.ucn.app.model.Estacionamiento;
import cl.ucn.app.model.OcupacionEstacionamiento;
import cl.ucn.app.model.Rol;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.model.Vehiculo;
import cl.ucn.app.repository.OcupacionEstacionamientoRepository;
import cl.ucn.app.repository.ReservaEstacionamientoRepository;
import cl.ucn.app.service.HistorialEstacionamientoService.AccesoDenegadoException;
import cl.ucn.app.service.HistorialEstacionamientoService.Historial;
import jakarta.persistence.EntityManager;

class HistorialEstacionamientoServiceTest {

    private static final Long USUARIO_ID = 1L;
    private static final Long OTRO_USUARIO_ID = 2L;

    private static final ZoneId ZONA =
            ZoneId.of("America/Santiago");

    private static final LocalDateTime AHORA =
            LocalDateTime.of(2026, 12, 8, 12, 0);

    private ReservaEstacionamientoRepository reservaRepository;
    private OcupacionEstacionamientoRepository ocupacionRepository;
    private EntityManager em;

    private HistorialEstacionamientoService service;

    private Usuario usuario;
    private Rol rol;

    @BeforeEach
    void setUp() {
        reservaRepository = mock(ReservaEstacionamientoRepository.class);
        ocupacionRepository = mock(OcupacionEstacionamientoRepository.class);
        em = mock(EntityManager.class);

        Clock clock = Clock.fixed(
                AHORA.atZone(ZONA).toInstant(),
                ZONA
        );

        service = new HistorialEstacionamientoService(
                reservaRepository,
                ocupacionRepository,
                clock
        );

        usuario = mock(Usuario.class);
        rol = mock(Rol.class);

        when(usuario.getActivo()).thenReturn(true);
        when(usuario.getRol()).thenReturn(rol);

        when(reservaRepository.buscarHistorial(
                any(), any(), any(), any()))
                .thenReturn(List.of());

        when(ocupacionRepository.buscarHistorial(
                eq(em), any(), any(), any(), any()))
                .thenReturn(List.of());

        // Simula la transacción sin conectarse a PostgreSQL.
        doAnswer(invocacion -> {
            Function<EntityManager, ?> operacion =
                    invocacion.getArgument(0);

            return operacion.apply(em);
        }).when(ocupacionRepository).enTransaccion(any());
    }

    private void configurarUsuario(String nombreRol) {
        when(reservaRepository.findUsuarioConRol(USUARIO_ID))
                .thenReturn(usuario);

        when(rol.getNombre()).thenReturn(nombreRol);
    }

    @Test
    void estudianteSoloPuedeConsultarSuPropioHistorial() {
        configurarUsuario("ESTUDIANTE");

        LocalDate desde = LocalDate.of(2026, 12, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 8);

        Historial resultado = service.consultar(
                USUARIO_ID,
                OTRO_USUARIO_ID,
                " ab123 ",
                desde,
                hasta
        );

        assertFalse(resultado.puedeVerTodos());

        verify(reservaRepository).buscarHistorial(
                eq(USUARIO_ID),
                eq("%AB123%"),
                eq(desde.atStartOfDay()),
                eq(hasta.plusDays(1).atStartOfDay())
        );

        verify(ocupacionRepository).buscarHistorial(
                eq(em),
                eq(USUARIO_ID),
                eq("%AB123%"),
                eq(desde.atStartOfDay()),
                eq(hasta.plusDays(1).atStartOfDay())
        );
    }

    @Test
    void docenteSoloPuedeConsultarSuPropioHistorial() {
        configurarUsuario("DOCENTE");

        Historial resultado = service.consultar(
                USUARIO_ID,
                OTRO_USUARIO_ID,
                null,
                null,
                null
        );

        assertFalse(resultado.puedeVerTodos());

        verify(reservaRepository).buscarHistorial(
                eq(USUARIO_ID), isNull(), isNull(), isNull()
        );
    }

    @Test
    void administradorPuedeConsultarHistorialDeOtroUsuario() {
        configurarUsuario("ADMIN");

        Historial resultado = service.consultar(
                USUARIO_ID,
                OTRO_USUARIO_ID,
                null,
                null,
                null
        );

        assertTrue(resultado.puedeVerTodos());

        verify(reservaRepository).buscarHistorial(
                eq(OTRO_USUARIO_ID),
                isNull(),
                isNull(),
                isNull()
        );
    }

    @Test
    void encargadoPuedeConsultarTodosLosRegistros() {
        configurarUsuario("ENCARGADO_ESTACIONAMIENTO");

        Historial resultado = service.consultar(
                USUARIO_ID,
                null,
                null,
                null,
                null
        );

        assertTrue(resultado.puedeVerTodos());

        verify(reservaRepository).buscarHistorial(
                isNull(), isNull(), isNull(), isNull()
        );
    }

    @Test
    void rechazaUsuarioInexistente() {
        when(reservaRepository.findUsuarioConRol(USUARIO_ID))
                .thenReturn(null);

        assertThrows(
                AccesoDenegadoException.class,
                () -> service.consultar(
                        USUARIO_ID, null, null, null, null)
        );

        verify(reservaRepository, never())
                .buscarHistorial(any(), any(), any(), any());

        verifyNoInteractions(ocupacionRepository);
    }

    @Test
    void rechazaUsuarioInactivo() {
        when(reservaRepository.findUsuarioConRol(USUARIO_ID))
                .thenReturn(usuario);

        when(usuario.getActivo()).thenReturn(false);

        assertThrows(
                AccesoDenegadoException.class,
                () -> service.consultar(
                        USUARIO_ID, null, null, null, null)
        );

        verifyNoInteractions(ocupacionRepository);
    }

    @Test
    void rechazaUsuarioSinRol() {
        when(reservaRepository.findUsuarioConRol(USUARIO_ID))
                .thenReturn(usuario);

        when(usuario.getRol()).thenReturn(null);

        assertThrows(
                AccesoDenegadoException.class,
                () -> service.consultar(
                        USUARIO_ID, null, null, null, null)
        );

        verifyNoInteractions(ocupacionRepository);
    }

    @Test
    void rechazaRolNoAutorizado() {
        configurarUsuario("OTRO_ROL");

        assertThrows(
                AccesoDenegadoException.class,
                () -> service.consultar(
                        USUARIO_ID, null, null, null, null)
        );

        verify(reservaRepository, never())
                .buscarHistorial(any(), any(), any(), any());

        verifyNoInteractions(ocupacionRepository);
    }

    @Test
    void rechazaFechaHastaAnteriorAFechaDesde() {
        configurarUsuario("ADMIN");

        LocalDate desde = LocalDate.of(2026, 12, 10);
        LocalDate hasta = LocalDate.of(2026, 12, 5);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.consultar(
                        USUARIO_ID, null, null, desde, hasta)
        );

        verify(reservaRepository, never())
                .buscarHistorial(any(), any(), any(), any());

        verifyNoInteractions(ocupacionRepository);
    }

    @Test
    void calculaDuracionDeOcupacionesActivasYCerradas() {
        configurarUsuario("ADMIN");

        OcupacionEstacionamiento activa =
                mock(OcupacionEstacionamiento.class);

        OcupacionEstacionamiento cerrada =
                mock(OcupacionEstacionamiento.class);

        Usuario propietario = mock(Usuario.class);
        Vehiculo vehiculo = mock(Vehiculo.class);
        Estacionamiento estacionamiento =
                mock(Estacionamiento.class);

        LocalDateTime ingresoActivo = AHORA.minusMinutes(45);
        LocalDateTime ingresoCerrado = AHORA.minusHours(3);
        LocalDateTime salidaCerrada = AHORA.minusHours(2);

        when(activa.getId()).thenReturn(10L);
        when(activa.getFechaHoraIngreso()).thenReturn(ingresoActivo);
        when(activa.getFechaHoraSalida()).thenReturn(null);
        when(activa.getVehiculo()).thenReturn(vehiculo);
        when(activa.getEstacionamiento()).thenReturn(estacionamiento);

        when(cerrada.getId()).thenReturn(11L);
        when(cerrada.getFechaHoraIngreso()).thenReturn(ingresoCerrado);
        when(cerrada.getFechaHoraSalida()).thenReturn(salidaCerrada);
        when(cerrada.getVehiculo()).thenReturn(vehiculo);
        when(cerrada.getEstacionamiento()).thenReturn(estacionamiento);

        when(vehiculo.getPropietario()).thenReturn(propietario);
        when(vehiculo.getPatente()).thenReturn("AB1234");
        when(propietario.getNombre()).thenReturn("Usuario de prueba");
        when(estacionamiento.getCodigo()).thenReturn("E001");

        when(ocupacionRepository.buscarHistorial(
                eq(em), any(), any(), any(), any()))
                .thenReturn(List.of(activa, cerrada));

        Historial resultado = service.consultar(
                USUARIO_ID, null, null, null, null
        );

        assertEquals(2, resultado.ocupaciones().size());

        var ocupacionActiva = resultado.ocupaciones().get(0);

        assertTrue(ocupacionActiva.activa());
        assertEquals(45, ocupacionActiva.minutosUso());
        assertNull(ocupacionActiva.salida());

        var ocupacionCerrada = resultado.ocupaciones().get(1);

        assertFalse(ocupacionCerrada.activa());
        assertEquals(60, ocupacionCerrada.minutosUso());
        assertEquals(salidaCerrada, ocupacionCerrada.salida());
    }
}
