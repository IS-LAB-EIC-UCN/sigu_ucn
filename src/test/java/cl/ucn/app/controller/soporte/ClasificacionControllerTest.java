package cl.ucn.app.controller.soporte;

import com.fasterxml.jackson.core.JsonParseException;
import cl.ucn.app.model.soporte.EstadoTicket;
import cl.ucn.app.model.soporte.ComentarioDetalle;
import cl.ucn.app.model.soporte.PrioridadTicket;
import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.service.soporte.ClasificacionService;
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
class ClasificacionControllerTest {

    @Mock
    private Context ctx;

    @Mock
    private ClasificacionService service;

    @Mock
    private Ticket ticket;

    private ClasificacionController controller;

    @BeforeEach
    void setUp() {
        controller = new ClasificacionController(service);
        when(ctx.sessionAttribute("usuarioId")).thenReturn(4L);
        lenient().when(ctx.sessionAttribute("soporteCsrf")).thenReturn("token");
        lenient().when(ctx.header("X-CSRF-Token")).thenReturn("token");
        when(ctx.status(anyInt())).thenReturn(ctx);
    }

    @Test
    void definirPrioridad_cuerpoJsonInvalido_responde400() {
        prepararJsonInvalido();
        when(ctx.pathParam("id")).thenReturn("1");
        controller.definirPrioridad(ctx);
        verify(ctx).status(400);
        verifyNoInteractions(service);
    }

    @Test
    void definirPrioridad_valorInvalido_responde400() {
        when(ctx.pathParam("id")).thenReturn("1");
        doReturn(new ClasificacionController.PrioridadRequest("CRITICA"))
                .when(ctx).bodyAsClass(ClasificacionController.PrioridadRequest.class);
        controller.definirPrioridad(ctx);
        verify(ctx).status(400);
        verifyNoInteractions(service);
    }

    @Test
    void definirPrioridad_valorAusente_responde400() {
        when(ctx.pathParam("id")).thenReturn("1");
        doReturn(new ClasificacionController.PrioridadRequest(null))
                .when(ctx).bodyAsClass(ClasificacionController.PrioridadRequest.class);
        controller.definirPrioridad(ctx);
        verify(ctx).status(400);
        verifyNoInteractions(service);
    }

    @Test
    void definirPrioridad_sinPermiso_responde403() {
        prepararPrioridadAlta();
        when(service.definirPrioridad(1L, PrioridadTicket.ALTA, 4L))
                .thenThrow(new SecurityException("Sin permiso."));
        controller.definirPrioridad(ctx);
        verify(ctx).status(403);
    }

    @Test
    void definirPrioridad_baseRechazaElDato_responde400YNo500() {
        prepararPrioridadAlta();
        when(service.definirPrioridad(1L, PrioridadTicket.ALTA, 4L)).thenThrow(new jakarta.persistence.PersistenceException(
                new java.sql.SQLException("invalid byte sequence for encoding \"UTF8\": 0x00", "22021")));
        controller.definirPrioridad(ctx);
        verify(ctx).status(400);
    }

    @Test
    void definirPrioridad_violacionDeUnicidad_responde409YNo500() {
        prepararPrioridadAlta();
        when(service.definirPrioridad(1L, PrioridadTicket.ALTA, 4L)).thenThrow(new jakarta.persistence.PersistenceException(
                new java.sql.SQLException("duplicate key value violates unique constraint", "23505")));
        controller.definirPrioridad(ctx);
        verify(ctx).status(409);
    }

    @Test
    void definirPrioridad_ticketCerrado_responde409() {
        prepararPrioridadAlta();
        when(service.definirPrioridad(1L, PrioridadTicket.ALTA, 4L))
                .thenThrow(new IllegalStateException("Ticket cerrado."));
        controller.definirPrioridad(ctx);
        verify(ctx).status(409);
    }

    @Test
    void definirPrioridad_correcta_responde200() {
        prepararPrioridadAlta();
        when(service.definirPrioridad(1L, PrioridadTicket.ALTA, 4L)).thenReturn(ticket);
        when(ticket.getId()).thenReturn(1L);
        when(ticket.getEstado()).thenReturn(EstadoTicket.ASIGNADO);
        when(ticket.getPrioridad()).thenReturn(PrioridadTicket.ALTA);
        controller.definirPrioridad(ctx);
        verify(ctx).status(200);
        verify(ctx).json(Map.of("exito", true, "mensaje", "Prioridad guardada correctamente.",
                "datos", Map.of("id", 1L, "estado", "ASIGNADO", "prioridad", "ALTA")));
    }

    @Test
    void clasificarTicket_cuerpoJsonInvalido_responde400() {
        prepararJsonInvalido();
        when(ctx.pathParam("id")).thenReturn("1");
        controller.clasificarTicket(ctx);
        verify(ctx).status(400);
    }

    private void prepararPrioridadAlta() {
        when(ctx.pathParam("id")).thenReturn("1");
        doReturn(new ClasificacionController.PrioridadRequest("ALTA"))
                .when(ctx).bodyAsClass(ClasificacionController.PrioridadRequest.class);
    }

    private void prepararJsonInvalido() {
        when(ctx.bodyAsClass(any())).thenAnswer(invocacion -> {
            throw new JsonParseException(null, "JSON mal formado");
        });
    }
}
