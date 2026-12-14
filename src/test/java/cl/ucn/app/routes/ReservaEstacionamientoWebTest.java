package cl.ucn.app.routes;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.function.BiFunction;

import cl.ucn.app.controller.AdminEstacionamientoController;
import cl.ucn.app.controller.EstacionamientoController;
import cl.ucn.app.controller.ReservaEstacionamientoController;
import cl.ucn.app.controller.VehiculoController;
import cl.ucn.app.model.Estacionamiento;
import cl.ucn.app.model.ReservaEstacionamiento;
import cl.ucn.app.model.Rol;
import cl.ucn.app.model.TipoEstacionamiento;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.model.Vehiculo;
import cl.ucn.app.repository.EstacionamientoRepository;
import cl.ucn.app.repository.ReservaEstacionamientoRepository;
import cl.ucn.app.repository.UsuarioRepository;
import cl.ucn.app.repository.VehiculoRepository;
import cl.ucn.app.service.EstacionamientoService;
import cl.ucn.app.service.ReservaEstacionamientoService;
import cl.ucn.app.service.VehiculoService;
import gg.jte.ContentType;
import gg.jte.TemplateEngine;
import gg.jte.resolve.ResourceCodeResolver;
import io.javalin.Javalin;
import io.javalin.rendering.template.JavalinJte;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ReservaEstacionamientoWebTest {
    private static final String PERSONAL = "/estacionamientos/vehiculos/nuevo";
    private static final String ADMIN = "/estacionamientos/admin/reservas";
    private static final String CANCELAR = "/estacionamientos/reservas/";
    private static final String DISPONIBILIDAD = "/estacionamientos/disponibilidad";
    private static final String RESERVAR = "/estacionamientos/reservar";
    private static final String SCRIPT_DISPONIBILIDAD = "/js/disponibilidad-estacionamientos.js";
    private static final String FECHAS = "fechaHoraInicio=2030-01-01T10:00&fechaHoraFin=2030-01-01T11:00";
    private static final LocalDateTime AHORA = LocalDateTime.of(2030, 1, 1, 9, 0);
    private static final Pattern FORMULARIO = Pattern.compile("<form\\s+method=\"post\"\\s+action=\"([^\"]+)\"\\s*>");

    @TempDir
    Path jteClasses;

    private Javalin app;
    private HttpClient http;
    private ReservaEstacionamientoRepository reservas;
    private VehiculoRepository vehiculosRepo;
    private EstacionamientoRepository espacios;
    private VehiculoService vehiculos;
    private EntityManager em;
    private Usuario propietario;
    private Usuario administrador;
    private Estacionamiento espacio;

    @BeforeEach
    void preparar() {
        reservas = mock(ReservaEstacionamientoRepository.class);
        vehiculos = mock(VehiculoService.class);
        em = mock(EntityManager.class);
        vehiculosRepo = mock(VehiculoRepository.class);
        espacios = mock(EstacionamientoRepository.class);
        propietario = usuario(1L, "Propietaria", "DOCENTE", true);
        administrador = usuario(2L, "Administrador", "ADMIN", true);
        usuario(3L, "Cuenta inactiva", "ADMIN", false);
        usuario(4L, "Cuenta sin permiso", "VISITANTE", true);
        var propio = spy(new Vehiculo("ABCD12", propietario));
        when(propio.getId()).thenReturn(7L);
        when(vehiculos.listarVehiculos(1L)).thenReturn(List.of(propio));
        when(vehiculosRepo.findById(7L)).thenReturn(propio);
        when(vehiculosRepo.findById(8L)).thenReturn(new Vehiculo("EFGH34", administrador));
        espacio = mock(Estacionamiento.class);
        when(espacio.getId()).thenReturn(10L);
        when(espacio.getCodigo()).thenReturn("C01");
        when(espacio.getTipo()).thenReturn(TipoEstacionamiento.COMUN);
        when(espacio.getHabilitado()).thenReturn(true);
        configurarEspacioBloqueado(espacio);

        ZoneId zona = ZoneId.of("America/Santiago");
        Clock clock = Clock.fixed(AHORA.atZone(zona).toInstant(), zona);
        var service = new ReservaEstacionamientoService(reservas, mock(UsuarioRepository.class),
                vehiculosRepo, espacios, clock);
        var renderer = new JavalinJte(TemplateEngine.create(new ResourceCodeResolver("jte"),
                jteClasses, ContentType.Html, getClass().getClassLoader()));
        app = Javalin.create(config -> {
            config.fileRenderer(renderer);
            config.staticFiles.add("/static");
            VehiculoRoutes.register(config, new VehiculoController(vehiculos, service));
            EstacionamientoRoutes.register(config, new AdminEstacionamientoController(
                    new EstacionamientoService(espacios, reservas, clock)), new ReservaEstacionamientoController(service),
                    new EstacionamientoController(service));
            config.routes.get("/sesion-de-prueba/{id}", ctx -> {
                long id = Long.parseLong(ctx.pathParam("id"));
                ctx.sessionAttribute("usuarioId", id);
                ctx.sessionAttribute("usuarioNombre", "Cuenta de prueba");
                ctx.sessionAttribute("usuarioRol", id == 2L ? "DOCENTE" : "ADMIN");
                ctx.status(204);
            });
        }).start("127.0.0.1", 0);
        http = HttpClient.newBuilder().cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL)).build();
    }

    @AfterEach
    void cerrar() {
        if (http != null) {
            http.close();
        }
        if (app != null) {
            app.stop();
        }
    }

    @Test
    void formularioPersonalUsaElIdRenderizadoYActualizaElHistorial() throws Exception {
        var pendiente = reserva(100L, propietario, "ABCD12", "PENDIENTE", AHORA.plusHours(1));
        var aprobadaIniciada = reserva(101L, propietario, "EFGH34", "APROBADA", AHORA);
        var vencida = reserva(102L, propietario, "IJKL56", "PENDIENTE", AHORA.minusHours(1));
        var cancelada = reserva(103L, propietario, "MNOP78", "CANCELADA", AHORA.minusHours(2));
        when(reservas.findByUsuarioId(1L)).thenReturn(List.of(pendiente, aprobadaIniciada, vencida, cancelada));
        iniciarSesion(1L);

        var pagina = get(PERSONAL);
        assertEquals(200, pagina.statusCode());
        for (String texto : List.of("Mis reservas", "C01", "ABCD12", "EFGH34", "IJKL56", "MNOP78",
                "01/01/2030 10:00", "01/01/2030 11:00", "PENDIENTE", "APROBADA", "VENCIDA", "CANCELADA",
                "<summary>Cancelar reserva</summary>", "¿Confirmas la cancelación de esta reserva?")) {
            assertTrue(pagina.body().contains(texto), texto);
        }
        assertFalse(pagina.body().contains("Propietario"));
        assertEquals(List.of(CANCELAR + "100/cancelar"), formulariosDeCancelacion(pagina.body()));

        var accion = formulariosDeCancelacion(pagina.body()).getFirst();
        var respuesta = post(accion, tokenDeFormulario(pagina.body(), accion));
        assertRedireccion(respuesta, 303, PERSONAL + "#mis-reservas");
        verify(reservas).findByIdBloqueada(em, 100L);
        assertEquals("CANCELADA", pendiente.getEstado());
        assertEquals("PENDIENTE", vencida.getEstado());
        var despues = get(PERSONAL).body();
        assertTrue(despues.contains("Reserva cancelada correctamente."));
        assertTrue(formulariosDeCancelacion(despues).isEmpty());
        assertFormularioDisponibilidad(despues);
        assertFalse(get(PERSONAL).body().contains("Reserva cancelada correctamente."));
    }

    @Test
    void desdeElCatalogoElAdminCancelaLaFilaAjenaConElFormularioRenderizado() throws Exception {
        var ajena = reserva(201L, propietario, "ABCD12", "APROBADA", AHORA.plusHours(1));
        var propia = reserva(202L, administrador, "EFGH34", "PENDIENTE", AHORA.plusHours(2));
        when(reservas.findAllConDetalle()).thenReturn(List.of(ajena, propia));
        iniciarSesion(2L);

        var catalogo = get("/estacionamientos/admin");
        assertEquals(200, catalogo.statusCode());
        assertTrue(catalogo.body().contains("href=\"" + ADMIN + "\">Administrar reservas</a>"));
        var pagina = get(ADMIN);
        assertEquals(200, pagina.statusCode());
        assertTrue(pagina.body().contains("Propietaria (usuario1@ucn.test)"));
        assertTrue(pagina.body().contains("Administrador (usuario2@ucn.test)"));
        var formularios = formulariosDeCancelacion(pagina.body());
        assertEquals(List.of(ADMIN + "/201/cancelar", ADMIN + "/202/cancelar"), formularios);

        assertRedireccion(post(formularios.getFirst(), tokenDeFormulario(pagina.body(), formularios.getFirst())), 303, ADMIN);
        verify(reservas).findByIdBloqueada(em, 201L);
        assertEquals("CANCELADA", ajena.getEstado());
        assertEquals("PENDIENTE", propia.getEstado());
        assertEquals(List.of(ADMIN + "/202/cancelar"), formulariosDeCancelacion(get(ADMIN).body()));
    }

    @Test
    void sinSesionRedirigeAlLoginYGetNoCancela() throws Exception {
        assertRedireccion(get(PERSONAL), 302, "/login");
        assertRedireccion(get(ADMIN), 302, "/login");
        assertRedireccion(post(CANCELAR + "100/cancelar", ""), 302, "/login");
        assertRedireccion(post(ADMIN + "/100/cancelar", ""), 302, "/login");
        iniciarSesion(1L);
        assertTrue(get(CANCELAR + "100/cancelar").statusCode() >= 400);
        verifyNoInteractions(reservas);
    }

    @Test
    void exigeCuentaActivaYRolAdministrativoDeLaBase() throws Exception {
        iniciarSesion(1L);
        assertEquals(403, get(ADMIN).statusCode());
        String token = tokenDeFormulario(get(PERSONAL).body(), RESERVAR);
        assertEquals(403, post(ADMIN + "/100/cancelar", token + "&usuarioId=2&rol=ADMIN").statusCode());
        var ajena = reserva(200L, administrador, "EFGH34", "PENDIENTE", AHORA.plusHours(1));
        assertRedireccion(post(CANCELAR + "200/cancelar", token + "&usuarioId=2"), 303, PERSONAL + "#mis-reservas");
        assertTrue(get(PERSONAL).body().contains("No se encontró la reserva solicitada."));
        assertEquals("PENDIENTE", ajena.getEstado());

        iniciarSesion(3L);
        assertEquals(403, get(PERSONAL).statusCode());
        assertEquals(403, post(CANCELAR + "100/cancelar", token).statusCode());
        assertEquals(403, get(ADMIN).statusCode());
        assertEquals(403, post(ADMIN + "/100/cancelar", token).statusCode());
        verify(reservas, never()).findAllConDetalle();
        verify(reservas, never()).findByIdBloqueada(any(), any());
    }

    @ParameterizedTest
    @CsvSource({"texto, El identificador de la reserva no es válido.", "0, El identificador de la reserva no es válido.",
            "-1, El identificador de la reserva no es válido.", "999, No se encontró la reserva solicitada."})
    void manejaIdentificadoresInvalidosOInexistentes(String id, String aviso) throws Exception {
        iniciarSesion(1L);

        assertRedireccion(postDesdeVistaPersonal(CANCELAR + id + "/cancelar", ""), 303, PERSONAL + "#mis-reservas");
        assertTrue(get(PERSONAL).body().contains(aviso));
        verify(reservas, never()).findByIdBloqueada(any(), any());
    }

    @Test
    void errorDeRegistroDeVehiculoConservaLaVistaPersonalCompleta() throws Exception {
        var propia = reserva(100L, propietario, "ABCD12", "PENDIENTE", AHORA.plusHours(1));
        when(reservas.findByUsuarioId(1L)).thenReturn(List.of(propia));
        doThrow(new IllegalArgumentException("Patente inválida.")).when(vehiculos).registrarVehiculo("?", 1L);
        iniciarSesion(1L);

        var respuesta = post("/estacionamientos/vehiculos",
                tokenDeFormulario(get(PERSONAL).body(), "/estacionamientos/vehiculos") + "&patente=%3F");

        assertEquals(400, respuesta.statusCode());
        assertTrue(respuesta.body().contains("Patente inválida."));
        assertTrue(respuesta.body().contains("Mis reservas"));
        assertEquals(List.of(CANCELAR + "100/cancelar"), formulariosDeCancelacion(respuesta.body()));
        assertFormularioDisponibilidad(respuesta.body());
    }

    @Test
    void renderizaElFormularioAunqueElCatalogoEsteVacioYSirveElScriptDesdeJavalin() throws Exception {
        iniciarSesion(1L);

        var pagina = get(PERSONAL);
        assertEquals(200, pagina.statusCode());
        assertFormularioDisponibilidad(pagina.body());
        assertTrue(pagina.body().contains("value=\"7\""));
        assertTrue(pagina.body().contains("ABCD12"));
        assertFalse(pagina.body().contains("<select id=\"estacionamientoId\""));
        assertTrue(pagina.body().indexOf("id=\"vehiculoId\"") < pagina.body().indexOf("id=\"fechaHoraInicio\""));
        assertTrue(pagina.body().indexOf("id=\"fechaHoraInicio\"") < pagina.body().indexOf("id=\"fechaHoraFin\""));
        assertTrue(pagina.body().indexOf("id=\"fechaHoraFin\"") < pagina.body().indexOf("id=\"reserva-resultados\""));
        assertTrue(pagina.body().indexOf("id=\"reserva-resultados\"") < pagina.body().indexOf("disabled"));
        verifyNoInteractions(espacios);

        var script = get(SCRIPT_DISPONIBILIDAD);
        assertEquals(200, script.statusCode());
        assertTrue(script.headers().firstValue("Content-Type").orElseThrow().contains("javascript"));
        assertTrue(script.body().contains("new AbortController()"));
        assertTrue(script.body().contains("radio.name = \"estacionamientoId\""));
    }

    @Test
    void muestraComoRegistrarUnVehiculoCuandoElUsuarioNoTieneNinguno() throws Exception {
        iniciarSesion(2L);

        var pagina = get(PERSONAL);
        assertEquals(200, pagina.statusCode());
        assertTrue(pagina.body().contains("Primero debes registrar un vehículo"));
        assertTrue(pagina.body().contains("Mis reservas"));
        assertTrue(pagina.body().contains("action=\"/estacionamientos/vehiculos\""));
        assertFalse(pagina.body().contains("id=\"formulario-reserva\""));
        assertFalse(pagina.body().contains(SCRIPT_DISPONIBILIDAD));
    }

    @Test
    void disponibilidadDevuelveSoloLosCamposAcordadosConIdDecimalYUtf8() throws Exception {
        var segundo = mock(Estacionamiento.class);
        when(segundo.getId()).thenReturn(Long.MAX_VALUE);
        when(segundo.getCodigo()).thenReturn("Ñ\"\\\t\n\r\b\f\0\37 🚗");
        when(segundo.getTipo()).thenReturn(TipoEstacionamiento.DOCENTES);
        when(espacios.findDisponiblesEnIntervalo(any(), any(), any())).thenReturn(List.of(espacio, segundo));
        iniciarSesion(1L);

        assertJson(get(consulta(7)), 200, "{\"estacionamientos\":["
                + "{\"id\":\"10\",\"codigo\":\"C01\",\"tipo\":\"COMUN\"},"
                + "{\"id\":\"9223372036854775807\",\"codigo\":\"Ñ\\\"\\\\"
                + "\\u0009\\u000a\\u000d\\u0008\\u000c\\u0000\\u001f 🚗\",\"tipo\":\"DOCENTES\"}]}");
        verify(reservas, never()).save(any(), any());
    }

    @Test
    void disponibilidadVaciaEsUnaConsultaExitosa() throws Exception {
        iniciarSesion(1L);

        assertJson(get(consulta(7)), 200, "{\"estacionamientos\":[]}");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "", "?" + FECHAS, "?vehiculoId=7&fechaHoraInicio=2030-01-01T10:00",
        "?vehiculoId=7&fechaHoraFin=2030-01-01T11:00",
        "?vehiculoId=7&vehiculoId=7&" + FECHAS, "?vehiculoId=7&vehiculoId=8&" + FECHAS,
        "?vehiculoId=7&" + FECHAS + "&fechaHoraInicio=2030-01-01T10:00",
        "?vehiculoId=7&" + FECHAS + "&fechaHoraFin=2030-01-01T11:00",
        "?vehiculoId=&" + FECHAS, "?vehiculoId=%20&" + FECHAS, "?vehiculoId=abc&" + FECHAS,
        "?vehiculoId=0&" + FECHAS, "?vehiculoId=-7&" + FECHAS, "?vehiculoId=9223372036854775808&" + FECHAS,
        "?vehiculoId=7&fechaHoraInicio=2030-02-30T10:00&fechaHoraFin=2030-03-01T11:00",
        "?vehiculoId=7&fechaHoraInicio=2030-01-01T10:00&fechaHoraFin=2030-01-01T11:00Z",
        "?vehiculoId=7&fechaHoraInicio=2030-01-01T10:00&fechaHoraFin=2030-01-01T10:00",
        "?vehiculoId=7&fechaHoraInicio=2030-01-01T08:59&fechaHoraFin=2030-01-01T11:00"
    })
    void rechazaParametrosAusentesRepetidosOMalFormadosEIntervalosInvalidos(String query) throws Exception {
        iniciarSesion(1L);

        assertJson(get(DISPONIBILIDAD + query), 400,
                "{\"codigo\":\"PARAMETROS_INVALIDOS\",\"mensaje\":\"Revisa el vehículo y el intervalo solicitado.\"}");
        verifyNoInteractions(reservas, vehiculosRepo, espacios);
    }

    @Test
    void ignoraLaIdentidadDeLaConsultaSiNoExisteSesion() throws Exception {
        assertJson(get(consulta(7) + "&usuarioId=1"), 401,
                "{\"codigo\":\"SESION_REQUERIDA\",\"mensaje\":\"Inicia sesión para consultar disponibilidad.\"}");
        verifyNoInteractions(reservas, vehiculosRepo, espacios);
    }

    @ParameterizedTest
    @ValueSource(longs = {3, 4, 999})
    void rechazaCuentaInactivaRolNoAutorizadoYUsuarioDeSesionInexistente(long id) throws Exception {
        iniciarSesion(id);

        assertJson(get(consulta(7) + "&usuarioId=1&usuarioRol=DOCENTE"), 403,
                "{\"codigo\":\"ACCESO_DENEGADO\",\"mensaje\":\"Tu cuenta no tiene acceso a esta consulta.\"}");
        verify(reservas).findUsuarioConRol(id);
        verify(reservas, never()).findUsuarioConRol(1L);
        verifyNoInteractions(vehiculosRepo, espacios);
    }

    @Test
    void ocultaSiElVehiculoEsAjenoOInexistenteAunqueSeEnviaOtroUsuario() throws Exception {
        iniciarSesion(1L);
        String cuerpo = "{\"codigo\":\"VEHICULO_NO_DISPONIBLE\",\"mensaje\":\"No se encontró el vehículo solicitado.\"}";

        assertJson(get(consulta(8) + "&usuarioId=2"), 404, cuerpo);
        assertJson(get(consulta(999)), 404, cuerpo);
        verify(reservas, never()).findUsuarioConRol(2L);
        verifyNoInteractions(espacios);
    }

    @Test
    void informaConflictoSinDetallesDeLaReserva() throws Exception {
        when(reservas.existsOverlappingReservationForVehicle(eq(7L), any(), any())).thenReturn(true);
        iniciarSesion(1L);

        assertJson(get(consulta(7)), 409, "{\"codigo\":\"VEHICULO_CONFLICTO\","
                + "\"mensaje\":\"El vehículo ya tiene una reserva en ese horario.\"}");
        verifyNoInteractions(espacios);
    }

    @Test
    void ocultaLosDetallesDeUnErrorInesperado() throws Exception {
        when(espacios.findDisponiblesEnIntervalo(any(), any(), any()))
                .thenThrow(new IllegalStateException("Detalle interno de persistencia"));
        iniciarSesion(1L);

        assertJson(get(consulta(7)), 500, "{\"codigo\":\"ERROR_INTERNO\","
                + "\"mensaje\":\"No se pudo consultar la disponibilidad. Inténtalo nuevamente.\"}");
    }

    @Test
    void registroConservaElAvisoDeAccesoDenegadoYLaRedireccion() throws Exception {
        iniciarSesion(4L);

        String token = tokenDeFormulario(get(PERSONAL).body(), "/estacionamientos/vehiculos");
        assertRedireccion(post(RESERVAR, token + "&vehiculoId=7&estacionamientoId=10&" + FECHAS),
                302, PERSONAL + "?errorReserva=1");
        var pagina = get(PERSONAL + "?errorReserva=1");
        assertEquals(200, pagina.statusCode());
        assertTrue(pagina.body().contains("Tu rol no permite reservar estacionamientos."));
        verify(reservas, never()).save(any(), any());
    }

    @Test
    void registroValidoTodaviaGuardaYRedirige() throws Exception {
        iniciarSesion(1L);

        String destino = PERSONAL + "?reserva=1";
        assertRedireccion(postDesdeVistaPersonal(RESERVAR, "vehiculoId=7&estacionamientoId=10&" + FECHAS), 302, destino);
        verify(reservas).save(eq(em), any(ReservaEstacionamiento.class));
        assertTrue(get(destino).body().contains("Reserva confirmada correctamente."));
    }

    @Test
    void registroDeVehiculoAjenoEInexistenteMuestraElMismoAvisoYConservaElFormulario() throws Exception {
        iniciarSesion(1L);
        String destino = PERSONAL + "?errorReserva=1";

        assertRedireccion(postDesdeVistaPersonal(RESERVAR, "vehiculoId=8&estacionamientoId=10&" + FECHAS), 302, destino);
        var ajeno = get(destino);
        assertRedireccion(postDesdeVistaPersonal(RESERVAR, "vehiculoId=999&estacionamientoId=10&" + FECHAS), 302, destino);
        var inexistente = get(destino);

        assertEquals(200, ajeno.statusCode());
        assertEquals(200, inexistente.statusCode());
        assertEquals(ajeno.body(), inexistente.body());
        assertTrue(ajeno.body().contains("No se encontró el vehículo solicitado."));
        assertFormularioDisponibilidad(ajeno.body());
        verifyNoInteractions(espacios);
        verify(reservas, never()).save(any(), any());
    }

    @Test
    void registroAceptaElIdDe64BitsDevueltoPorDisponibilidad() throws Exception {
        var seleccion = mock(Estacionamiento.class);
        when(seleccion.getId()).thenReturn(Long.MAX_VALUE);
        when(seleccion.getCodigo()).thenReturn("D01");
        when(seleccion.getTipo()).thenReturn(TipoEstacionamiento.DOCENTES);
        when(seleccion.getHabilitado()).thenReturn(true);
        configurarEspacioBloqueado(seleccion);
        when(espacios.findDisponiblesEnIntervalo(any(), any(), any())).thenReturn(List.of(seleccion));
        iniciarSesion(1L);

        var respuesta = get(consulta(7));
        assertEquals(200, respuesta.statusCode());
        var id = Pattern.compile("\"id\":\"([0-9]+)\"").matcher(respuesta.body());
        assertTrue(id.find());
        assertEquals(Long.toString(Long.MAX_VALUE), id.group(1));
        assertRedireccion(postDesdeVistaPersonal(RESERVAR, "vehiculoId=7&estacionamientoId=" + id.group(1) + "&" + FECHAS),
                302, PERSONAL + "?reserva=1");
        verify(espacios).conEstacionamientoBloqueado(eq(Long.MAX_VALUE), any());
        verify(reservas).save(eq(em), any(ReservaEstacionamiento.class));
    }

    private void configurarEspacioBloqueado(Estacionamiento espacioBloqueado) {
        when(espacios.conEstacionamientoBloqueado(eq(espacioBloqueado.getId()), any())).thenAnswer(invocacion -> {
            BiFunction<EntityManager, Estacionamiento, Object> operacion = invocacion.getArgument(1);
            return operacion.apply(em, espacioBloqueado);
        });
    }

    private void assertFormularioDisponibilidad(String html) {
        assertTrue(html.contains("id=\"formulario-reserva\""));
        assertTrue(html.contains("method=\"post\" action=\"" + RESERVAR + "\""));
        assertTrue(html.contains("data-disponibilidad=\"" + DISPONIBILIDAD + "\""));
        assertTrue(html.contains("id=\"reserva-resultados\""));
        assertTrue(html.contains("class=\"primary-btn\" disabled"));
        assertTrue(html.contains("src=\"" + SCRIPT_DISPONIBILIDAD + "\" defer"));
    }

    private String consulta(long vehiculoId) {
        return DISPONIBILIDAD + "?vehiculoId=" + vehiculoId + "&" + FECHAS;
    }

    private void assertJson(HttpResponse<String> respuesta, int estado, String cuerpo) {
        assertEquals(estado, respuesta.statusCode());
        String tipo = respuesta.headers().firstValue("Content-Type").orElseThrow();
        assertTrue(tipo.matches("(?i)application/json\\s*;\\s*charset=utf-8"), tipo);
        assertEquals("no-store", respuesta.headers().firstValue("Cache-Control").orElseThrow());
        assertEquals(cuerpo, respuesta.body());
    }

    private Usuario usuario(long id, String nombre, String rol, boolean activo) {
        Usuario usuario = mock(Usuario.class);
        Rol rolDeUsuario = mock(Rol.class);
        when(rolDeUsuario.getNombre()).thenReturn(rol);
        when(usuario.getId()).thenReturn(id);
        when(usuario.getNombre()).thenReturn(nombre);
        when(usuario.getCorreo()).thenReturn("usuario" + id + "@ucn.test");
        when(usuario.getRol()).thenReturn(rolDeUsuario);
        when(usuario.getActivo()).thenReturn(activo);
        when(reservas.findUsuarioConRol(id)).thenReturn(usuario);
        return usuario;
    }

    private ReservaEstacionamiento reserva(long id, Usuario usuario, String patente, String estado, LocalDateTime desde) {
        Vehiculo vehiculo = mock(Vehiculo.class);
        when(vehiculo.getPatente()).thenReturn(patente);
        var reserva = spy(new ReservaEstacionamiento(desde, desde.plusHours(1), estado, usuario, vehiculo, espacio));
        when(reserva.getId()).thenReturn(id);
        when(reservas.findById(id)).thenReturn(reserva);
        when(reservas.findByIdBloqueada(em, id)).thenReturn(reserva);
        return reserva;
    }

    private void iniciarSesion(long id) throws IOException, InterruptedException {
        assertEquals(204, get("/sesion-de-prueba/" + id).statusCode());
    }

    private HttpResponse<String> get(String ruta) throws IOException, InterruptedException {
        return http.send(HttpRequest.newBuilder(uri(ruta)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void protegeLasEscriturasYLosFormulariosLegitimosConElTokenDeSesion() throws Exception {
        String catalogo = "/estacionamientos/admin";
        String habilitacion = catalogo + "/10/habilitacion";
        String altaVehiculo = "/estacionamientos/vehiculos";
        iniciarSesion(2L);
        for (String ruta : List.of(altaVehiculo, RESERVAR, CANCELAR + "100/cancelar",
                ADMIN + "/100/cancelar", catalogo, habilitacion)) {
            assertEquals(403, post(ruta, "").statusCode(), ruta);
            assertEquals(403, post(ruta, "token=incorrecto").statusCode(), ruta);
        }
        verifyNoInteractions(espacios, reservas, em);
        verify(vehiculos, never()).registrarVehiculo(any(), any());

        when(espacios.findAll()).thenReturn(List.of(espacio));
        String pagina = get(catalogo).body();
        assertRedireccion(post(catalogo, tokenDeFormulario(pagina, catalogo)
                + "&codigo=C02&tipo=COMUN&habilitado=true"), 303, catalogo);
        assertRedireccion(post(habilitacion, tokenDeFormulario(pagina, habilitacion)
                + "&habilitado=false"), 303, catalogo);
        verify(espacios).save(argThat(e -> "C02".equals(e.getCodigo())));
        verify(espacio).setHabilitado(false);

        iniciarSesion(1L);
        assertRedireccion(post(altaVehiculo, tokenDeFormulario(get(PERSONAL).body(), altaVehiculo)
                + "&patente=ABCD12"), 302, PERSONAL + "?creado=1");
        verify(vehiculos).registrarVehiculo("ABCD12", 1L);
    }

    private HttpResponse<String> postDesdeVistaPersonal(String ruta, String datos)
            throws IOException, InterruptedException {
        return post(ruta, tokenDeFormulario(get(PERSONAL).body(), RESERVAR) + "&" + datos);
    }

    private String tokenDeFormulario(String html, String accion) {
        var formulario = Pattern.compile("(?s)<form\\b[^>]*action=\"" + Pattern.quote(accion)
                + "\"[^>]*>(.*?)</form>").matcher(html);
        assertTrue(formulario.find(), accion);
        var token = Pattern.compile("name=\"token\" value=\"([^\"]+)\"").matcher(formulario.group(1));
        assertTrue(token.find(), accion);
        return "token=" + token.group(1);
    }

    private HttpResponse<String> post(String ruta, String datos) throws IOException, InterruptedException {
        var solicitud = HttpRequest.newBuilder(uri(ruta)).header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(datos)).build();
        return http.send(solicitud, HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String ruta) {
        return URI.create("http://127.0.0.1:" + app.port() + ruta);
    }

    private void assertRedireccion(HttpResponse<String> respuesta, int estado, String destino) {
        assertEquals(estado, respuesta.statusCode());
        assertEquals(destino, respuesta.headers().firstValue("Location").orElseThrow());
    }

    private List<String> formulariosDeCancelacion(String html) {
        var coincidencias = FORMULARIO.matcher(html);
        List<String> acciones = new ArrayList<>();
        while (coincidencias.find()) {
            String accion = coincidencias.group(1);
            if (accion.endsWith("/cancelar")) {
                acciones.add(accion);
            }
        }
        return acciones;
    }
}
