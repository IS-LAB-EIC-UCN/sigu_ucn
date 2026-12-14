package cl.ucn.app.service.reglas;

import cl.ucn.app.model.Espacio;
import cl.ucn.app.service.ReservaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReglaSalaHabilitadaTest {

    private static final LocalDate MANANA = LocalDate.now().plusDays(1);

    private ReglaSalaHabilitada regla;

    @BeforeEach
    void preparar() {
        regla = new ReglaSalaHabilitada();
    }

    @Test
    void aceptaUnaSalaHabilitada() {
        Espacio sala = new Espacio("Sala de estudio", "SALA", 20, true);
        assertDoesNotThrow(() ->
                regla.validar(MANANA, LocalTime.of(10, 0), LocalTime.of(11, 0), 1L, sala));
    }

    @Test
    void rechazaUnaSalaDeshabilitada() {
        Espacio sala = new Espacio("Sala de estudio", "SALA", 20, false);
        assertThrows(ReservaException.class, () ->
                regla.validar(MANANA, LocalTime.of(10, 0), LocalTime.of(11, 0), 1L, sala));
    }

    @Test
    void rechazaUnaSalaInexistente() {
        assertThrows(ReservaException.class, () ->
                regla.validar(MANANA, LocalTime.of(10, 0), LocalTime.of(11, 0), 1L, null));
    }
}
