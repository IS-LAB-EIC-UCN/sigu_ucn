
package cl.ucn.app.routes;

import cl.ucn.app.controller.IngresoEstacionamientoController;
import cl.ucn.app.service.IngresoEstacionamientoService;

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
import java.util.regex.Pattern;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class IngresoEstacionamientoWebTest {

    private static final String RUTA = "/estacionamientos/ingreso";

    private static final Pattern TOKEN =
            Pattern.compile("name=\"token\" value=\"([^\"]+)\"");

    @TempDir
    Path jteClasses;

    private Javalin app;
    private HttpClient http;
    private IngresoEstacionamientoService service;

    @BeforeEach
    void preparar() {

        service = mock(IngresoEstacionamientoService.class);
        when(service.listarOpciones(1L)).thenReturn(
                new IngresoEstacionamientoService.OpcionesIngreso(
                        List.of("ABCD12"),
                        List.of("C01"),
                        List.of(
                                new IngresoEstacionamientoService.OpcionAutorizacion(
                                    9L, "ABCD12", "C01")
                        )
                )
        );

when(service.listarOpciones(2L)).thenThrow(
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

            IngresoEstacionamientoRoutes.register(
                    config, new IngresoEstacionamientoController(service));

            config.routes.get("/sesion-de-prueba/{id}", ctx -> {

                ctx.sessionAttribute(
                        "usuarioId", Long.parseLong(ctx.pathParam("id")));

                ctx.sessionAttribute(
                        "usuarioNombre", "Cuenta de prueba");

                ctx.sessionAttribute(
                        "usuarioRol", "ENCARGADO_ESTACIONAMIENTO");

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
                get(RUTA).headers()
                        .firstValue("Location").orElseThrow());

        assertEquals("/login",
                post(RUTA, "patente=ABCD12").headers()
                        .firstValue("Location").orElseThrow());

        verifyNoInteractions(service);
    }

    @Test
    void bloqueaAlUsuarioNoAutorizadoEnLasTresRutas()
            throws Exception {

        get("/sesion-de-prueba/2");

        assertEquals(403, get(RUTA).statusCode());

        assertEquals(403,
                post(RUTA, "patente=ABCD12").statusCode());

        assertEquals(403,
                post(RUTA + "/autorizaciones",
                        "patente=ABCD12").statusCode());

        verify(service, never())
                .registrarIngreso(any(), any(), any());

        verify(service, never())
                .autorizarIngreso(any(), any(), any(), any());
    }

    @Test
    void formularioRealRegistraIngresoYMuestraMensajeUnaVez()
            throws Exception {

        get("/sesion-de-prueba/1");

        var formulario = get(RUTA);

        assertEquals(200, formulario.statusCode());
        assertTrue(formulario.body().contains("Registrar ingreso (HU-06)"));
        assertTrue(formulario.body().contains("Registrar autorización excepcional"));

        String token = token(formulario.body());

        when(service.registrarIngreso(1L, "ABCD12", null))
                .thenReturn(
                        new IngresoEstacionamientoService.ResultadoIngreso(
                                5L, "ABCD12", "C01",
                                LocalDateTime.of(2030, 1, 1, 10, 0),
                                false));

        var resultado = post(RUTA,
                "token=" + token + "&patente=ABCD12");

        assertEquals(303, resultado.statusCode());

        assertEquals(RUTA, resultado.headers()
                .firstValue("Location").orElseThrow());

        assertTrue(get(RUTA).body()
                .contains("Ingreso registrado correctamente: ABCD12"));

        assertFalse(get(RUTA).body()
                .contains("Ingreso registrado correctamente"));
    }

    @Test
    void muestraErrorDeNegocioYSinTokenNoEjecuta() throws Exception {

        get("/sesion-de-prueba/1");

        String token = token(get(RUTA).body());

        assertEquals(403,
                post(RUTA, "patente=ABCD12").statusCode());

        verify(service, never())
                .registrarIngreso(any(), any(), any());

        when(service.registrarIngreso(1L, "ABCD12", null))
                .thenThrow(new IllegalArgumentException(
                        "El espacio está ocupado."));

        assertEquals(303,
                post(RUTA, "token=" + token + "&patente=ABCD12")
                        .statusCode());

        var pagina = get(RUTA);

        assertTrue(pagina.body().contains("El espacio está ocupado."));
        assertTrue(pagina.body().contains("role=\"alert\""));
    }

    @Test
    void permiteRegistrarAutorizacionYUsarSuId() throws Exception {

        get("/sesion-de-prueba/1");

        String token = token(get(RUTA).body());

        when(service.autorizarIngreso(1L, "ABCD12", "C01", "Visita"))
                .thenReturn(
                        new IngresoEstacionamientoService.ResultadoAutorizacion(
                                9L, "ABCD12", "C01",
                                LocalDateTime.of(2030, 1, 1, 10, 30)));

        assertEquals(303,
                post(RUTA + "/autorizaciones",
                        "token=" + token
                        + "&patente=ABCD12&codigo=C01&motivo=Visita")
                        .statusCode());

        assertTrue(get(RUTA).body().contains("ID: 9"));

        when(service.registrarIngreso(1L, "ABCD12", 9L))
                .thenReturn(
                        new IngresoEstacionamientoService.ResultadoIngreso(
                                5L, "ABCD12", "C01",
                                LocalDateTime.of(2030, 1, 1, 10, 0),
                                true));

        assertEquals(303,
                post(RUTA, "token=" + token
                        + "&patente=ABCD12&autorizacionId=9")
                        .statusCode());

        assertTrue(get(RUTA).body()
                .contains("(autorización excepcional)"));
    }

    private String token(String html) {

        var matcher = TOKEN.matcher(html);

        assertTrue(matcher.find(),
                "El formulario debe incluir el token.");

        return matcher.group(1);
    }

    private HttpResponse<String> get(String path) throws Exception {

        return http.send(
                HttpRequest.newBuilder(uri(path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(
            String path, String body) throws Exception {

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
