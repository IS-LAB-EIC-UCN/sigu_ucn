package cl.ucn.app.controller.soporte;

import com.fasterxml.jackson.core.JsonParseException;
import cl.ucn.app.model.soporte.EstadoTicket;
import cl.ucn.app.model.soporte.ComentarioDetalle;
import cl.ucn.app.model.soporte.PrioridadTicket;
import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.service.soporte.ComentarioService;
import cl.ucn.app.service.soporte.HistorialService;
import io.javalin.http.Context;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ComentarioControllerTest {

    @Mock
    private Context ctx;

    @Mock
    private ComentarioService service;

    @Mock
    private HistorialService historial;

    @Mock
    private Ticket ticket;

    private ComentarioController controller;

    @BeforeEach
    void setUp() {
        controller = new ComentarioController(service, historial);
        when(ctx.sessionAttribute("usuarioId")).thenReturn(4L);
        lenient().when(ctx.sessionAttribute("soporteCsrf")).thenReturn("token");
        lenient().when(ctx.header("X-CSRF-Token")).thenReturn("token");
        when(ctx.status(anyInt())).thenReturn(ctx);
    }

    @Test
    void agregarComentario_correcto_responde201() {
        prepararComentario();
        ComentarioDetalle detalle = new ComentarioDetalle(2L, "Autor", "Texto", "2026-12-10T10:00:00");
        when(service.agregarComentario(1L, "Texto", 4L)).thenReturn(detalle);
        controller.agregarComentario(ctx);
        verify(ctx).status(201);
        verify(ctx).json(Map.of("exito", true, "mensaje", "Comentario agregado correctamente.", "datos", detalle));
    }

    @Test
    void agregarComentario_cerrado_responde409() {
        prepararComentario();
        when(service.agregarComentario(1L, "Texto", 4L)).thenThrow(new IllegalStateException("Ticket cerrado."));
        controller.agregarComentario(ctx);
        verify(ctx).status(409);
    }

    @Test
    void agregarComentario_sinPermiso_responde403() {
        prepararComentario();
        when(service.agregarComentario(1L, "Texto", 4L)).thenThrow(new SecurityException("Sin permiso."));
        controller.agregarComentario(ctx);
        verify(ctx).status(403);
    }

    @Test
    void agregarComentario_jsonInvalido_responde400() {
        prepararJsonInvalido();
        when(ctx.pathParam("id")).thenReturn("1");
        controller.agregarComentario(ctx);
        verify(ctx).status(400);
        verifyNoInteractions(service);
    }

    @Test
    void agregarComentario_csrfInvalido_responde403() {
        when(ctx.header("X-CSRF-Token")).thenReturn("incorrecto");
        controller.agregarComentario(ctx);
        verify(ctx).status(403);
        verifyNoInteractions(service);
    }

    @Test
    void listarComentarios_sinSesion_responde401() {
        when(ctx.sessionAttribute("usuarioId")).thenReturn(null);
        controller.listarComentarios(ctx);
        verify(ctx).status(401);
        verifyNoInteractions(service);
    }

    @Test
    void listarComentarios_ticketAjeno_responde403() {
        when(ctx.pathParam("id")).thenReturn("1");
        when(service.listarComentarios(1L, 4L)).thenThrow(new SecurityException("Sin permiso."));
        controller.listarComentarios(ctx);
        verify(ctx).status(403);
    }

    @Test
    void listarComentarios_autorizado_responde200() {
        when(ctx.pathParam("id")).thenReturn("1");
        List<ComentarioDetalle> comentarios = List.of(new ComentarioDetalle(2L, "Autor", "Texto", "2026-12-10T10:00:00"));
        when(service.listarComentarios(1L, 4L)).thenReturn(comentarios);
        controller.listarComentarios(ctx);
        verify(ctx).status(200);
        verify(ctx).json(Map.of("exito", true, "mensaje", "Comentarios del ticket.", "datos", comentarios));
    }

    private void prepararJsonInvalido() {
        when(ctx.bodyAsClass(any())).thenAnswer(invocacion -> {
            throw new JsonParseException(null, "JSON mal formado");
        });
    }

    private void prepararComentario() {
        when(ctx.pathParam("id")).thenReturn("1");
        doReturn(new ComentarioController.ComentarioRequest("Texto"))
                .when(ctx).bodyAsClass(ComentarioController.ComentarioRequest.class);
    }
}
