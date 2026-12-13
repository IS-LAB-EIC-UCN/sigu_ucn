package cl.ucn.app.controller;

import cl.ucn.app.service.EspacioService;
import cl.ucn.app.service.ReservaService;
import cl.ucn.app.service.ReservaException;
import io.javalin.http.Context;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MisReservasControllerTest {

    @Mock
    private EspacioService espacioService;

    @Mock
    private ReservaService reservaService;

    @Mock
    private Context ctx;

    private MisReservasController controller;

    @BeforeEach
    void preparar() {
        controller = new MisReservasController(
                espacioService, reservaService);
    }

    @Test
    void historialSinSesionRedirigeAlLogin() {
        controller.misReservas(ctx);

        verify(ctx).redirect("/login");
        verifyNoInteractions(reservaService);
    }

    @Test
    void cancelarSinSesionRedirigeAlLogin() {
        controller.cancelar(ctx);

        verify(ctx).redirect("/login");
        verifyNoInteractions(reservaService);
    }

    @Test
    void cancelarConIdInvalidoMuestraError() {
        when(ctx.<Long>sessionAttribute("usuarioId"))
                .thenReturn(1L);

        when(ctx.pathParam("id")).thenReturn("abc");

        controller.cancelar(ctx);

        verify(ctx).sessionAttribute(
                "flashError",
                "El identificador de la reserva no es válido.");

        verify(ctx).redirect("/reservas/mis-reservas");
        verifyNoInteractions(reservaService);
    }

    @Test
    void cancelarConIdNegativoMuestraError() {
        when(ctx.<Long>sessionAttribute("usuarioId"))
                .thenReturn(1L);

        when(ctx.pathParam("id")).thenReturn("-5");

        controller.cancelar(ctx);

        verify(ctx).sessionAttribute(
                "flashError",
                "El identificador de la reserva no es válido.");

        verifyNoInteractions(reservaService);
    }

    @Test
    void cancelarConErrorInesperadoMuestraMensajeControlado() {
        when(ctx.<Long>sessionAttribute("usuarioId"))
                .thenReturn(1L);

        when(ctx.pathParam("id")).thenReturn("10");

        doThrow(new RuntimeException("Error de base de datos"))
                .when(reservaService).cancelar(10L, 1L);

        controller.cancelar(ctx);

        verify(ctx).sessionAttribute(
                "flashError",
                "No fue posible cancelar la reserva. Intente nuevamente.");

        verify(ctx).redirect("/reservas/mis-reservas");
    }

    @Test
    void cancelarReservaAjenaMuestraError() {
        when(ctx.<Long>sessionAttribute("usuarioId"))
                .thenReturn(1L);

        when(ctx.pathParam("id")).thenReturn("10");

        String mensaje = "No puede cancelar una reserva que pertenece a otro usuario.";

        doThrow(new ReservaException(mensaje))
                .when(reservaService).cancelar(10L, 1L);

        controller.cancelar(ctx);

        verify(ctx).sessionAttribute("flashError", mensaje);
        verify(ctx).redirect("/reservas/mis-reservas");
    }

    @Test
    void historialConFechaInvalidaMuestraError() {
        when(ctx.<Long>sessionAttribute("usuarioId"))
                .thenReturn(1L);

        when(ctx.queryParam("sala")).thenReturn(null);

        when(ctx.queryParam("fecha"))
                .thenReturn("fecha-invalida");

        controller.misReservas(ctx);

        verify(ctx).sessionAttribute(
                "flashError",
                "La fecha ingresada no es válida.");

        verify(ctx).redirect("/reservas/mis-reservas");
        verifyNoInteractions(reservaService);
    }

    @Test
    void historialConEstadoInvalidoMuestraError() {
        when(ctx.<Long>sessionAttribute("usuarioId"))
                .thenReturn(1L);

        when(ctx.queryParam("sala")).thenReturn(null);
        when(ctx.queryParam("fecha")).thenReturn(null);

        when(ctx.queryParam("estado"))
                .thenReturn("INEXISTENTE");

        controller.misReservas(ctx);

        verify(ctx).sessionAttribute(
                "flashError",
                "El estado seleccionado no es válido.");

        verify(ctx).redirect("/reservas/mis-reservas");
        verifyNoInteractions(reservaService);
    }
}