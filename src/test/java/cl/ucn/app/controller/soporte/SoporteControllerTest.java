package cl.ucn.app.controller.soporte;

import com.fasterxml.jackson.core.JsonParseException;
import cl.ucn.app.model.soporte.EstadoTicket;
import cl.ucn.app.model.soporte.PrioridadTicket;
import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.service.soporte.TicketService;
import io.javalin.http.Context;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SoporteControllerTest {

    @Mock
    private Context ctx;

    @Mock
    private TicketService service;

    @Mock
    private Ticket ticket;

    private SoporteController controller;

    @BeforeEach
    void setUp() {
        controller = new SoporteController(service);
        when(ctx.sessionAttribute("usuarioId")).thenReturn(4L);
        when(ctx.sessionAttribute("soporteCsrf")).thenReturn("token");
        when(ctx.header("X-CSRF-Token")).thenReturn("token");
        when(ctx.status(anyInt())).thenReturn(ctx);
    }

    private void prepararJsonInvalido() {
        when(ctx.bodyAsClass(any())).thenAnswer(invocacion -> {
            throw new JsonParseException(null, "JSON mal formado");
        });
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
        doReturn(new SoporteController.PrioridadRequest("CRITICA"))
                .when(ctx).bodyAsClass(SoporteController.PrioridadRequest.class);
        controller.definirPrioridad(ctx);
        verify(ctx).status(400);
        verifyNoInteractions(service);
    }

    @Test
    void definirPrioridad_valorAusente_responde400() {
        when(ctx.pathParam("id")).thenReturn("1");
        doReturn(new SoporteController.PrioridadRequest(null))
                .when(ctx).bodyAsClass(SoporteController.PrioridadRequest.class);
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

    private void prepararPrioridadAlta() {
        when(ctx.pathParam("id")).thenReturn("1");
        doReturn(new SoporteController.PrioridadRequest("ALTA"))
                .when(ctx).bodyAsClass(SoporteController.PrioridadRequest.class);
    }

    @Test
    void clasificarTicket_cuerpoJsonInvalido_responde400() {
        prepararJsonInvalido();
        when(ctx.pathParam("id")).thenReturn("1");
        controller.clasificarTicket(ctx);
        verify(ctx).status(400);
    }

    @Test
    void cerrarTicket_cuerpoJsonInvalido_responde400() {
        prepararJsonInvalido();
        when(ctx.pathParam("id")).thenReturn("1");

        controller.cerrarTicket(ctx);

        verify(ctx).status(400);
    }

    @Test
    void iniciarResolucion_idNoNumerico_responde400ConMensajeClaro() {
        when(ctx.pathParam("id")).thenReturn("abc");

        controller.iniciarResolucion(ctx);

        verify(ctx).status(400);
        verify(ctx).json(argThat(respuesta ->
                "Los datos enviados no son válidos: Id de ticket no válido.".equals(((Map<?, ?>) respuesta).get("mensaje"))));
    }

    @Test
    void asignarTecnico_cuerpoJsonInvalido_responde400() {
        prepararJsonInvalido();
        when(ctx.pathParam("id")).thenReturn("1");

        controller.asignarTecnico(ctx);

        verify(ctx).status(400);
    }
}