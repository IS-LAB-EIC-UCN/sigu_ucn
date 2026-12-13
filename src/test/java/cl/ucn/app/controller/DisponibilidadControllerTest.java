package cl.ucn.app.controller;

import cl.ucn.app.repository.EspacioRepository;
import cl.ucn.app.service.DisponibilidadService;
import io.javalin.http.Context;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

@ExtendWith(MockitoExtension.class)
class DisponibilidadControllerTest {

    @Mock
    private DisponibilidadService disponibilidadService;

    @Mock
    private EspacioRepository espacioRepository;

    @Mock
    private Context ctx;

    private DisponibilidadController controller;

    @BeforeEach
    void preparar() {
        controller = new DisponibilidadController(
                disponibilidadService,
                espacioRepository
        );
    }

    @Test
    void consultarSinSesionRedirigeAlLogin() {
        controller.consultar(ctx);

        verify(ctx).redirect("/login");

        verifyNoInteractions(
                disponibilidadService,
                espacioRepository
        );
    }

    @Test
    void consultarConSalaNegativaMuestraError() {
        when(ctx.<Long>sessionAttribute("usuarioId"))
                .thenReturn(1L);

        when(ctx.queryParam("sala")).thenReturn("-5");
        when(ctx.queryParam("fecha")).thenReturn(null);

        when(espacioRepository.findDisponibles())
                .thenReturn(List.of());

        controller.consultar(ctx);

        verify(ctx).render(
                eq("reservas/disponibilidad.jte"),
                argThat(model -> "El identificador de la sala no es válido.".equals(model.get("error")))
        );

        verifyNoInteractions(disponibilidadService);
    }

    @Test
    void consultarConFechaInvalidaMuestraError() {
        when(ctx.<Long>sessionAttribute("usuarioId"))
                .thenReturn(1L);

        when(ctx.queryParam("sala")).thenReturn("1");
        when(ctx.queryParam("fecha")).thenReturn("abc");

        when(espacioRepository.findDisponibles())
                .thenReturn(List.of());

        controller.consultar(ctx);

        verify(ctx).render(
                eq("reservas/disponibilidad.jte"),
                argThat(model ->
                    "La fecha ingresada no es válida."
                            .equals(model.get("error"))
                )
        );

        verifyNoInteractions(disponibilidadService);
    }

    @Test
    void consultarConErrorInesperadoMuestraMensajeControlado() {
        when(ctx.<Long>sessionAttribute("usuarioId"))
                .thenReturn(1L);

        when(ctx.queryParam("sala")).thenReturn("1");

        when(ctx.queryParam("fecha"))
                .thenReturn("2027-01-15");

        when(espacioRepository.findDisponibles())
                .thenReturn(List.of());

        when(disponibilidadService.consultar(
                1L, LocalDate.of(2027, 1, 15)))
                .thenThrow(new RuntimeException(
                        "Error de base de datos"));

        controller.consultar(ctx);

        verify(ctx).render(
                eq("reservas/disponibilidad.jte"),
                argThat(model ->
                    "No se pudo consultar la disponibilidad en este momento. Intente nuevamente."
                            .equals(model.get("error"))
                )
        );
    }

    @Test
    void errorAlListarSalasMuestraMensajeControlado() {
        when(ctx.<Long>sessionAttribute("usuarioId"))
                .thenReturn(1L);

        when(espacioRepository.findDisponibles())
                .thenThrow(new RuntimeException(
                        "Error de base de datos"));

        controller.consultar(ctx);

        verify(ctx).render(
                eq("reservas/disponibilidad.jte"),
                argThat(model ->
                    "No fue posible cargar las salas. Intente nuevamente."
                            .equals(model.get("error"))
                    && List.of().equals(model.get("salas"))
                )
        );

        verifyNoInteractions(disponibilidadService);
    }
}
