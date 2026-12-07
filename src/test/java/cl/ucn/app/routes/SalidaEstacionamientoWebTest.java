package cl.ucn.app.routes;

import cl.ucn.app.controller.SalidaEstacionamientoController;
import cl.ucn.app.service.IngresoEstacionamientoService;
import cl.ucn.app.service.SalidaEstacionamientoService;

import gg.jte.ContentType;
import gg.jte.TemplateEngine;
import gg.jte.resolve.ResourceCodeResolver;

import io.javalin.Javalin;
import io.javalin.rendering.template.JavalinJte;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.net.*;
import java.net.http.*;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * HU-07-05 / HU-07-06: rutas, permisos y vista de salida.
 */
class SalidaEstacionamientoWebTest {

    private static final String RUTA = "/estacionamientos/salida";

    private static final Pattern TOKEN =
            Pattern.compile("name=\"token\" value=\"([^\"]+)\"");

    private static final LocalDateTime INGRESO =
            LocalDateTime.of(2030, 1, 1, 10, 0);

    @TempDir
    Path jteClasses;

    private Javalin app;
    private HttpClient http;
    private SalidaEstacionamientoService service;

    @BeforeEach
    void preparar() {

        service = mock(SalidaEstacionamientoService.class);

        when(service.listarOcupacionesActivas(1L)).thenReturn(List.of(
                new SalidaEstacionamientoService.OcupacionActiva(
                        "ABCD12", "C01", INGRESO, 95)));

        when(service.listarOcupacionesActivas(2L)).thenThrow(
                new IngresoEstacionamientoService.AccesoDenegadoException());

        doThrow(new IngresoEstacionamientoService.AccesoDenegadoException())
                .when(service).verificarEncargado(2L);

        var renderer = new JavalinJte(
                TemplateEngine.create(
                        new ResourceCodeResolver("jte"),
                        jteClasses,
                        ContentType.Html,
                        getClass().getClassLoader()));

        app = Javalin.create(config -> {

            config.fileRenderer(renderer);

            SalidaEstacionamientoRoutes.register(
                    config, new SalidaEstacionamientoController(service));

            config.routes.get("/sesion-de-prueba/{id}", ctx -> {
                ctx.sessionAttribute(
                        "usuarioId", Long.parseLong(ctx.pathParam("id")));
                ctx.sessionAttribute(
                        "usuarioNombre", "Cuenta de prueba");
                ctx.status(204);
            });

        }).start("127.0.0.1", 0);

        http = HttpClient.newBuilder()
                .cookieHandler(new CookieManager(
                        null, CookiePolicy.ACCEPT_ALL))
                .build();
    }

    @AfterEach
    void cerrar() {
        if (http != null) http.close();
        if (app != null) app.stop();
    }

    @Test
    void sinSesionRedirigeAlLogin() throws Exception {

        assertEquals("/login",
                get(RUTA).headers().firstValue("Location").orElseThrow());

        assertEquals("/login",
                post(RUTA, "patente=ABCD12").headers()
                        .firstValue("Location").orElseThrow());

        verifyNoInteractions(service);
    }

    @Test
    void bloqueaAUsuarioQueNoEsEncargado() throws Exception {

        get("/sesion-de-prueba/2");

        assertEquals(403, get(RUTA).statusCode());
        assertEquals(403, post(RUTA, "patente=ABCD12").statusCode());

        verify(service, never()).registrarSalida(any(), any());
    }

    @Test
    void muestraVehiculosDentroYRegistraSalidaConDuracion() throws Exception {

        get("/sesion-de-prueba/1");

        var formulario = get(RUTA);

        assertEquals(200, formulario.statusCode());
        assertTrue(formulario.body().contains("Registrar salida (HU-07)"));
        assertTrue(formulario.body().contains("ABCD12"));
        assertTrue(formulario.body().contains("1 h 35 min"));

        when(service.registrarSalida(1L, "ABCD12")).thenReturn(
                new SalidaEstacionamientoService.ResultadoSalida(
                        5L, "ABCD12", "C01",
                        INGRESO, INGRESO.plusMinutes(135),
                        135, 0, null));

        var resultado = post(RUTA,
                "token=" + token(formulario.body()) + "&patente=ABCD12");

        assertEquals(303, resultado.statusCode());
        assertEquals(RUTA,
                resultado.headers().firstValue("Location").orElseThrow());

        var pagina = get(RUTA).body();

        assertTrue(pagina.contains("Salida registrada correctamente: ABCD12"));
        assertTrue(pagina.contains("Tiempo de uso: 2 h 15 min"));

        // El mensaje se muestra una sola vez.
        assertFalse(get(RUTA).body().contains("Salida registrada correctamente"));
    }

    @Test
    void muestraAdvertenciaDeSobretiempo() throws Exception {

        get("/sesion-de-prueba/1");
        String token = token(get(RUTA).body());

        when(service.registrarSalida(1L, "ABCD12")).thenReturn(
                new SalidaEstacionamientoService.ResultadoSalida(
                        5L, "ABCD12", "C01",
                        INGRESO, INGRESO.plusMinutes(200),
                        200, 20, INGRESO.plusMinutes(190)));

        post(RUTA, "token=" + token + "&patente=ABCD12");

        var pagina = get(RUTA).body();

        assertTrue(pagina.contains("Sobretiempo"));
        assertTrue(pagina.contains("20 min"));
        assertTrue(pagina.contains("coordina con su titular"));
    }

    @Test
    void muestraErrorDeSalidaSinIngresoYSinTokenNoEjecuta() throws Exception {

        get("/sesion-de-prueba/1");
        String token = token(get(RUTA).body());

        assertEquals(403, post(RUTA, "patente=ABCD12").statusCode());
        verify(service, never()).registrarSalida(any(), any());

        when(service.registrarSalida(1L, "ABCD12")).thenThrow(
                new IllegalArgumentException(
                        "El vehículo ABCD12 no tiene un ingreso activo."));

        assertEquals(303,
                post(RUTA, "token=" + token + "&patente=ABCD12").statusCode());

        var pagina = get(RUTA).body();

        assertTrue(pagina.contains("no tiene un ingreso activo"));
        assertTrue(pagina.contains("alert-error"));
    }

    private String token(String html) {
        var matcher = TOKEN.matcher(html);
        assertTrue(matcher.find(), "El formulario debe incluir el token.");
        return matcher.group(1);
    }

    private HttpResponse<String> get(String path) throws Exception {
        return http.send(
                HttpRequest.newBuilder(uri(path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String body) throws Exception {
        return http.send(
                HttpRequest.newBuilder(uri(path))
                        .header("Content-Type",
                                "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + app.port() + path);
    }
}
