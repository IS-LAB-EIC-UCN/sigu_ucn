package cl.ucn.app.controller;

import cl.ucn.app.service.AdminReservaService;
import cl.ucn.app.service.EspacioService;
import cl.ucn.app.service.ReservaException;
import io.javalin.http.Context;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

@ExtendWith(MockitoExtension.class)
class AdminReservasControllerTest {

    @Mock
    private AdminReservaService adminReservaService;

    @Mock
    private EspacioService espacioService;

    @Mock
    private Context ctx;

    private AdminReservasController controller;

    @BeforeEach
    void preparar() {
        controller = new AdminReservasController(
                adminReservaService, espacioService
        );
    }

    @Test
    void listarPendientesSinSesionRedirigeAlLogin() {
        controller.listarPendientes(ctx);

        verify(ctx).redirect("/login");
        verifyNoInteractions(adminReservaService);
    }

    @Test
    void listarTodasSinSesionRedirigeAlLogin() {
        controller.listarTodas(ctx);

        verify(ctx).redirect("/login");
        verifyNoInteractions(adminReservaService);
    }

    @Test
    void usuarioSinPermisosRecibeError403() {
        when(ctx.<Long>sessionAttribute("usuarioId"))
                .thenReturn(1L);

        when(ctx.<String>sessionAttribute("usuarioRol"))
                .thenReturn("ESTUDIANTE");

        when(ctx.status(403)).thenReturn(ctx);

        controller.listarPendientes(ctx);

        verify(ctx).status(403);

        verify(ctx).render(
                eq("reservas/admin/acceso-denegado.jte"),
                anyMap()
        );

        verifyNoInteractions(adminReservaService);
    }

    @Test
    void aprobarSinSesionRedirigeAlLogin() {
        controller.aprobar(ctx);

        verify(ctx).redirect("/login");
        verifyNoInteractions(adminReservaService);
    }

    @Test
    void aprobarConIdNegativoMuestraError() {
        when(ctx.<Long>sessionAttribute("usuarioId"))
                .thenReturn(1L);

        when(ctx.<String>sessionAttribute("usuarioRol"))
                .thenReturn("ADMIN");

        when(ctx.pathParam("id")).thenReturn("-10");

        controller.aprobar(ctx);

        verify(ctx).sessionAttribute(
                "flashError",
                "Identificador de reserva inválido."
        );

        verify(ctx).redirect("/reservas/admin/pendientes");
        verifyNoInteractions(adminReservaService);
    }

    @Test
    void aprobarReservaQueYaComenzoMuestraError() {
        when(ctx.<Long>sessionAttribute("usuarioId"))
                .thenReturn(1L);

        when(ctx.<String>sessionAttribute("usuarioRol"))
                .thenReturn("ADMIN");

        when(ctx.pathParam("id")).thenReturn("10");

        String mensaje =
                "No se puede aprobar una reserva que ya comenzó.";

        when(adminReservaService.aprobar(10L))
                .thenThrow(new ReservaException(mensaje));

        controller.aprobar(ctx);

        verify(ctx).sessionAttribute("flashError", mensaje);
        verify(ctx).redirect("/reservas/admin/pendientes");
    }

    @Test
    void aprobarConErrorInesperadoMuestraMensajeControlado() {
        when(ctx.<Long>sessionAttribute("usuarioId"))
                .thenReturn(1L);

        when(ctx.<String>sessionAttribute("usuarioRol"))
                .thenReturn("ADMIN");

        when(ctx.pathParam("id")).thenReturn("10");

        when(adminReservaService.aprobar(10L))
                .thenThrow(new RuntimeException("Error de base de datos"));

        controller.aprobar(ctx);

        verify(ctx).sessionAttribute(
                "flashError",
                "Ocurrió un error inesperado. Intente nuevamente."
        );

        verify(ctx).redirect("/reservas/admin/pendientes");
    }

    @Test
    void rechazarSinSesionRedirigeAlLogin() {
        controller.rechazar(ctx);

        verify(ctx).redirect("/login");
        verifyNoInteractions(adminReservaService);
    }
}