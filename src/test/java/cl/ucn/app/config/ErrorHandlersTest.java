package cl.ucn.app.config;

import cl.ucn.app.exception.BusinessException;
import cl.ucn.app.exception.ForbiddenException;
import cl.ucn.app.exception.NotFoundException;
import cl.ucn.app.exception.ValidationException;
import cl.ucn.app.service.TutoriaValidacionException;
import io.javalin.http.Context;
import io.javalin.http.NotFoundResponse;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ErrorHandlersTest {

    private Context ctx;
    private HttpServletResponse res;

    @BeforeEach
    void setUp() {
        ctx = mock(Context.class);
        res = mock(HttpServletResponse.class);
        when(ctx.status(anyInt())).thenReturn(ctx);
        when(ctx.res()).thenReturn(res);
    }

    @Test
    void unaValidacionResponde400YRenderizaLaVistaDeError() {
        ErrorHandlers.manejarValidacion(
                new ValidationException("horaInicio", "La hora de inicio es obligatoria."), ctx);

        verify(ctx).status(400);
        Map<String, Object> modelo = capturarModelo();
        assertEquals("La hora de inicio es obligatoria.", modelo.get("mensaje"));
        assertEquals("Revisa los datos ingresados", modelo.get("encabezado"));
        assertEquals("Error - SIGU-UCN", modelo.get("title"));
    }

    @Test
    void unRecursoInexistenteResponde404() {
        ErrorHandlers.manejarNoEncontrado(new NotFoundException("La tutoría solicitada no existe."), ctx);

        verify(ctx).status(404);
        assertEquals("La tutoría solicitada no existe.", capturarModelo().get("mensaje"));
    }

    @Test
    void unPermisoInsuficienteResponde403() {
        ErrorHandlers.manejarProhibido(
                new ForbiddenException("Solo el administrador puede acceder a esta sección."), ctx);

        verify(ctx).status(403);
        assertEquals("Acceso restringido", capturarModelo().get("encabezado"));
    }

    @Test
    void unErrorDeNegocioGenericoResponde400() {
        ErrorHandlers.manejarNegocio(new BusinessException("No puedes reservar tu propia tutoría."), ctx);

        verify(ctx).status(400);
        assertEquals("No puedes reservar tu propia tutoría.", capturarModelo().get("mensaje"));
    }

    @Test
    void unFalloInesperadoResponde500ConMensajeGenericoYNoExponeElDetalle() {
        RuntimeException fallo = new RuntimeException("FATAL: password authentication failed for user postgres");

        ErrorHandlers.manejarInesperado(fallo, ctx);

        verify(ctx).status(500);
        Map<String, Object> modelo = capturarModelo();
        assertEquals(ErrorHandlers.MENSAJE_500, modelo.get("mensaje"));
        assertNotEquals(fallo.getMessage(), modelo.get("mensaje"));
        assertFalse(String.valueOf(modelo.get("mensaje")).contains("postgres"));
        assertEquals("Error inesperado", modelo.get("encabezado"));
    }

    @Test
    void unaRutaInexistenteUsaElMensajeDe404Controlado() {
        ErrorHandlers.manejarError404(ctx);

        verify(ctx).status(404);
        Map<String, Object> modelo = capturarModelo();
        assertEquals("Página no encontrada", modelo.get("encabezado"));
        assertTrue(String.valueOf(modelo.get("mensaje")).contains("no existe"));
    }

    @Test
    void elManejador404NoReemplazaElMensajeDeUnaExcepcionYaMostrada() {
        // Javalin ejecuta error(404) después de manejarNoEncontrado en la misma petición.
        ErrorHandlers.manejarNoEncontrado(new NotFoundException("La tutoría solicitada no existe."), ctx);
        verify(ctx).attribute(ErrorHandlers.ERROR_MOSTRADO, Boolean.TRUE);
        when(ctx.attribute(ErrorHandlers.ERROR_MOSTRADO)).thenReturn(Boolean.TRUE);

        ErrorHandlers.manejarError404(ctx);

        assertEquals("La tutoría solicitada no existe.", capturarModelo().get("mensaje"));
    }

    @Test
    void unaRutaInexistenteDeJavalinNoMuestraSuMensajeInterno() {
        ErrorHandlers.manejarHttp(new NotFoundResponse("Endpoint GET /tutorias/x/y not found"), ctx);

        verify(ctx).status(404);
        String mensaje = String.valueOf(capturarModelo().get("mensaje"));
        assertFalse(mensaje.contains("Endpoint"));
        assertTrue(mensaje.contains("no existe"));
    }

    @Test
    void noRenderizaSiLaRespuestaYaFueEnviada() {
        when(res.isCommitted()).thenReturn(true);

        ErrorHandlers.manejarInesperado(new RuntimeException("boom"), ctx);

        verify(ctx, never()).render(anyString(), anyMap());
    }

    @Test
    void tutoriaValidacionExceptionSigueSiendoUnaValidationException() {
        TutoriaValidacionException error = new TutoriaValidacionException("fecha", "La fecha es inválida.");

        assertInstanceOf(ValidationException.class, error);
        assertEquals("fecha", error.getCampo());
        assertEquals(Map.of("fecha", "La fecha es inválida."), error.getErrores());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> capturarModelo() {
        ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
        verify(ctx).render(eq(ErrorHandlers.VISTA_ERROR), captor.capture());
        return captor.getValue();
    }
}
