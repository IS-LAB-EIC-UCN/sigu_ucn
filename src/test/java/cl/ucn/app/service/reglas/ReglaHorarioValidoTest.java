package cl.ucn.app.service.reglas;

import cl.ucn.app.service.ReservaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReglaHorarioValidoTest {

    private static final LocalDate MANANA = LocalDate.now().plusDays(1);

    private ReglaHorarioValido regla;

    @BeforeEach
    void preparar() {
        regla = new ReglaHorarioValido();
    }

    @Test
    void aceptaUnHorarioValido() {
        assertDoesNotThrow(() ->
                regla.validar(MANANA, LocalTime.of(10, 0), LocalTime.of(11, 0), 1L, null));
    }

    @Test
    void rechazaCuandoLaHoraFinEsAnterior() {
        assertThrows(ReservaException.class, () ->
                regla.validar(MANANA, LocalTime.of(12, 0), LocalTime.of(10, 0), 1L, null));
    }

    @Test
    void rechazaCuandoAmbasHorasSonIguales() {
        assertThrows(ReservaException.class, () ->
                regla.validar(MANANA, LocalTime.of(10, 0), LocalTime.of(10, 0), 1L, null));
    }
}
