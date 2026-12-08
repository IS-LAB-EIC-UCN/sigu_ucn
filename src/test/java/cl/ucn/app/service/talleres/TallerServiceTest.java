package cl.ucn.app.service.talleres;

import cl.ucn.app.dto.talleres.NuevoTaller;
import cl.ucn.app.exception.ReglaNegocioException;
import cl.ucn.app.model.talleres.EstadoTaller;
import cl.ucn.app.model.talleres.Taller;
import cl.ucn.app.repository.talleres.TallerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Pruebas unitarias de TallerService (RF2, RF3): validaciones al registrar un taller. */
@ExtendWith(MockitoExtension.class)
class TallerServiceTest {

    /** "Hoy" fijo para que las pruebas no dependan de la fecha real. */
    private static final LocalDate HOY = LocalDate.of(2026, 12, 1);

    @Mock
    private TallerRepository tallerRepository;

    private TallerService tallerService;

    @BeforeEach
    void setUp() {
        Clock reloj = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneId.of("UTC"));
        tallerService = new TallerService(tallerRepository, reloj);
    }

    private static NuevoTaller datos(int cupo, LocalTime inicio, LocalTime fin) {
        return new NuevoTaller("  Introducción a Git  ", "   ", "tecnologia", HOY.plusDays(7),
                inicio, fin, "Laboratorio L1", cupo);
    }

    @Test
    @DisplayName("Registrar un taller válido lo guarda activo, con categoría en mayúsculas y textos limpios")
    void registrarTallerValidoLoGuarda() {
        when(tallerRepository.save(any(Taller.class))).thenAnswer(inv -> inv.getArgument(0));

        tallerService.registrar(datos(20, LocalTime.of(10, 0), LocalTime.of(12, 0)));

        ArgumentCaptor<Taller> captor = ArgumentCaptor.forClass(Taller.class);
        verify(tallerRepository).save(captor.capture());
        Taller guardado = captor.getValue();
        assertEquals("Introducción a Git", guardado.getNombre());
        assertEquals("TECNOLOGIA", guardado.getCategoria());
        assertNull(guardado.getDescripcion(), "Una descripción vacía se guarda como null");
        assertEquals(20, guardado.getCupoMaximo());
        assertEquals(EstadoTaller.ACTIVO, guardado.getEstado());
    }

    @Test
    @DisplayName("No se puede registrar un taller con cupo máximo cero")
    void registrarConCupoCeroLanzaExcepcion() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> tallerService.registrar(datos(0, LocalTime.of(10, 0), LocalTime.of(12, 0))));

        assertTrue(ex.getMessage().contains("cupo"));
        verify(tallerRepository, never()).save(any());
    }

    @Test
    @DisplayName("No se puede registrar un taller cuya hora de inicio no es anterior a la de término")
    void registrarConHorarioInvertidoLanzaExcepcion() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> tallerService.registrar(datos(10, LocalTime.of(15, 0), LocalTime.of(14, 0))));

        assertTrue(ex.getMessage().contains("hora de inicio"));
        verify(tallerRepository, never()).save(any());
    }
}
