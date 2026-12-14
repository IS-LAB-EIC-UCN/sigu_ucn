package cl.ucn.app.service.reglas;

import cl.ucn.app.repository.ReservaRepository;
import cl.ucn.app.service.ReservaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReglaSinConflictoTest {

    private static final LocalDate FECHA = LocalDate.of(2030, 1, 15);
    private static final LocalTime INICIO = LocalTime.of(10, 0);
    private static final LocalTime FIN = LocalTime.of(11, 0);

    @Mock
    private ReservaRepository reservaRepository;

    private ReglaSinConflicto regla;

    @BeforeEach
    void preparar() {
        regla = new ReglaSinConflicto(reservaRepository);
    }

    @Test
    void aceptaUnaReservaSinConflictos() {
        when(reservaRepository.existeConflicto(1L, FECHA, INICIO, FIN)).thenReturn(false);

        assertDoesNotThrow(() -> regla.validar(FECHA, INICIO, FIN, 1L, null));
    }

    @Test
    void rechazaUnaReservaConConflictoDeHorario() {
        when(reservaRepository.existeConflicto(1L, FECHA, INICIO, FIN)).thenReturn(true);

        ReservaException error = assertThrows(ReservaException.class,
                () -> regla.validar(FECHA, INICIO, FIN, 1L, null));
        assertEquals(ReglaSinConflicto.MENSAJE_CONFLICTO, error.getMessage());
    }
}
