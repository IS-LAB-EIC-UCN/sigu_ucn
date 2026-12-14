package cl.ucn.app.service.reglas;

import cl.ucn.app.model.Espacio;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.repository.EspacioRepository;
import cl.ucn.app.repository.ReservaRepository;
import cl.ucn.app.repository.UsuarioRepository;
import cl.ucn.app.service.ReservaException;
import cl.ucn.app.service.ReservaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas del diseño de reglas (RNF-09): la fábrica arma las reglas estándar y
 * ReservaService aplica cualquier regla nueva sin tener que modificarse.
 */
@ExtendWith(MockitoExtension.class)
class ReglasReservaTest {

    @Mock
    private ReservaRepository reservaRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private EspacioRepository espacioRepository;

    @Test
    void laFabricaArmaLasCuatroReglasEnOrden() {
        List<ReglaReserva> reglas = ReglasReservaFactory.crear(Clock.systemDefaultZone(), reservaRepository);

        assertEquals(4, reglas.size());
        assertInstanceOf(ReglaFechaFutura.class, reglas.get(0));
        assertInstanceOf(ReglaHorarioValido.class, reglas.get(1));
        assertInstanceOf(ReglaSalaHabilitada.class, reglas.get(2));
        assertInstanceOf(ReglaSinConflicto.class, reglas.get(3));
    }

    @Test
    void unaReglaNuevaSeAplicaSinModificarElServicio() {
        // Regla de ejemplo que no existe en el sistema: no se reserva en fin de semana
        ReglaReserva soloDiasHabiles = (fecha, inicio, fin, espacioId, espacio) -> {
            DayOfWeek dia = fecha.getDayOfWeek();
            if (dia == DayOfWeek.SATURDAY || dia == DayOfWeek.SUNDAY) {
                throw new ReservaException("Solo se puede reservar de lunes a viernes.");
            }
        };
        List<ReglaReserva> reglas = new ArrayList<>(ReglasReservaFactory.crear(Clock.systemDefaultZone(), reservaRepository));
        reglas.add(soloDiasHabiles);

        ReservaService servicio = new ReservaService(
                reservaRepository, Clock.systemDefaultZone(), usuarioRepository, espacioRepository, reglas);

        when(usuarioRepository.findById(1L)).thenReturn(new Usuario());
        when(espacioRepository.findById(2L)).thenReturn(new Espacio("Sala A101", "SALA", 40, true));

        LocalDate proximoSabado = LocalDate.now().plusDays(1).with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));
        ReservaException error = assertThrows(ReservaException.class, () -> servicio.crearReserva(
                1L, 2L, proximoSabado, LocalTime.of(10, 0), LocalTime.of(11, 0), "Estudio"));

        assertEquals("Solo se puede reservar de lunes a viernes.", error.getMessage());
        verify(reservaRepository, never()).guardar(any());
    }
}
