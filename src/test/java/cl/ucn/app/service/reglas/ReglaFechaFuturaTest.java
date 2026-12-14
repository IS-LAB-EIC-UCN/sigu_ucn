package cl.ucn.app.service.reglas;

import cl.ucn.app.service.ReservaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReglaFechaFuturaTest {

    private ReglaFechaFutura regla;

    @BeforeEach
    void preparar() {
        // "Ahora" fijo: 10 de enero de 2030 a las 10:00
        Clock reloj = Clock.fixed(Instant.parse("2030-01-10T10:00:00Z"), ZoneOffset.UTC);
        regla = new ReglaFechaFutura(reloj);
    }

    @Test
    void rechazaUnaFechaPasada() {
        assertThrows(ReservaException.class, () ->
                regla.validar(LocalDate.of(2030, 1, 9), LocalTime.of(12, 0), LocalTime.of(13, 0), 1L, null));
    }

    @Test
    void rechazaUnaHoraQueYaPasoEnElDiaActual() {
        assertThrows(ReservaException.class, () ->
                regla.validar(LocalDate.of(2030, 1, 10), LocalTime.of(9, 0), LocalTime.of(10, 0), 1L, null));
    }

    @Test
    void aceptaUnaFechaFutura() {
        assertDoesNotThrow(() ->
                regla.validar(LocalDate.of(2030, 1, 11), LocalTime.of(10, 0), LocalTime.of(11, 0), 1L, null));
    }
}
