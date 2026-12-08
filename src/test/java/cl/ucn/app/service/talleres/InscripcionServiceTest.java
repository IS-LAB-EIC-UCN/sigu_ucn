package cl.ucn.app.service.talleres;

import cl.ucn.app.dto.talleres.ResultadoAnulacion;
import cl.ucn.app.dto.talleres.ResultadoInscripcion;
import cl.ucn.app.exception.AccesoDenegadoException;
import cl.ucn.app.exception.ReglaNegocioException;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.model.talleres.EstadoInscripcion;
import cl.ucn.app.model.talleres.Inscripcion;
import cl.ucn.app.model.talleres.Taller;
import cl.ucn.app.repository.talleres.InscripcionRepository;
import cl.ucn.app.repository.talleres.ParticipanteRepository;
import cl.ucn.app.repository.talleres.TallerRepository;
import cl.ucn.app.service.talleres.reglas.ReglaInscripcion;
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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de InscripcionService (RF4, RF5, RF7).
 * Los repositorios y la regla son mocks: solo se prueba la lógica del servicio.
 */
@ExtendWith(MockitoExtension.class)
class InscripcionServiceTest {

    private static final Long TALLER_ID = 10L;
    private static final Long USUARIO_ID = 100L;

    @Mock
    private InscripcionRepository inscripcionRepository;
    @Mock
    private TallerRepository tallerRepository;
    @Mock
    private ParticipanteRepository participanteRepository;
    @Mock
    private ReglaInscripcion regla;

    private InscripcionService service;
    private Taller taller;
    private Usuario participante;

    @BeforeEach
    void setUp() {
        Clock reloj = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneId.of("UTC"));
        service = new InscripcionService(inscripcionRepository, tallerRepository, participanteRepository,
                List.of(regla), new PoliticaCupo(), reloj);

        taller = new Taller("Oratoria", null, "HABILIDADES", LocalDate.of(2026, 12, 10),
                LocalTime.of(10, 0), LocalTime.of(12, 0), "Sala B202", 2);
        taller.setId(TALLER_ID);
        participante = usuario(USUARIO_ID, "Ana Pérez");
    }

    private static Usuario usuario(Long id, String nombre) {
        // lenient: no todas las pruebas leen el id o el nombre del participante
        Usuario u = mock(Usuario.class);
        lenient().when(u.getId()).thenReturn(id);
        lenient().when(u.getNombre()).thenReturn(nombre);
        return u;
    }

    /** Prepara lo que inscribir() lee antes de decidir el estado. */
    private void prepararInscripcion(long inscritosActuales) {
        when(tallerRepository.findById(TALLER_ID)).thenReturn(Optional.of(taller));
        when(participanteRepository.findById(USUARIO_ID)).thenReturn(Optional.of(participante));
        when(inscripcionRepository.findVigentesByUsuario(USUARIO_ID)).thenReturn(List.of());
        when(inscripcionRepository.countByTallerAndEstado(TALLER_ID, EstadoInscripcion.INSCRITO))
                .thenReturn(inscritosActuales);
        when(inscripcionRepository.save(any(Inscripcion.class))).thenAnswer(inv -> {
            Inscripcion i = inv.getArgument(0);
            i.setId(55L);
            return i;
        });
    }

    @Test
    @DisplayName("Con cupo disponible, el participante queda INSCRITO")
    void inscribirConCupoQuedaInscrito() {
        prepararInscripcion(1);

        ResultadoInscripcion resultado = service.inscribir(TALLER_ID, USUARIO_ID);

        assertEquals(EstadoInscripcion.INSCRITO, resultado.estado());
        assertEquals(0, resultado.posicionEspera());
        assertEquals(55L, resultado.inscripcionId());
    }

    @Test
    @DisplayName("Con el taller lleno, el participante queda EN_ESPERA con su posición (no se supera el cupo)")
    void inscribirConTallerLlenoQuedaEnEspera() {
        prepararInscripcion(2);
        when(inscripcionRepository.countByTallerAndEstado(TALLER_ID, EstadoInscripcion.EN_ESPERA)).thenReturn(3L);

        ResultadoInscripcion resultado = service.inscribir(TALLER_ID, USUARIO_ID);

        assertEquals(EstadoInscripcion.EN_ESPERA, resultado.estado());
        assertEquals(3, resultado.posicionEspera());
    }

    @Test
    @DisplayName("Si una regla de negocio no se cumple, la inscripción no se guarda")
    void inscribirConReglaIncumplidaNoGuarda() {
        when(tallerRepository.findById(TALLER_ID)).thenReturn(Optional.of(taller));
        when(participanteRepository.findById(USUARIO_ID)).thenReturn(Optional.of(participante));
        when(inscripcionRepository.findVigentesByUsuario(USUARIO_ID)).thenReturn(List.of());
        doThrow(new ReglaNegocioException("Ya estás inscrito en este taller.")).when(regla).validar(any());

        assertThrows(ReglaNegocioException.class, () -> service.inscribir(TALLER_ID, USUARIO_ID));

        verify(inscripcionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Al anular una inscripción con cupo, el primero de la lista de espera pasa a INSCRITO")
    void anularInscritoPromueveAlPrimeroEnEspera() {
        Inscripcion anulada = new Inscripcion(taller, participante, EstadoInscripcion.INSCRITO);
        anulada.setId(1L);
        Inscripcion enEspera = new Inscripcion(taller, usuario(200L, "Bruno Soto"), EstadoInscripcion.EN_ESPERA);
        enEspera.setId(2L);
        when(inscripcionRepository.findById(1L)).thenReturn(Optional.of(anulada));
        when(inscripcionRepository.findPrimeraEnEspera(TALLER_ID)).thenReturn(Optional.of(enEspera));

        ResultadoAnulacion resultado = service.anular(1L, USUARIO_ID, false);

        assertEquals(EstadoInscripcion.ANULADA, anulada.getEstado());
        assertEquals(EstadoInscripcion.INSCRITO, enEspera.getEstado());
        assertTrue(resultado.huboPromocion());
        assertEquals("Bruno Soto", resultado.promovidoNombre());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Inscripcion>> captor = ArgumentCaptor.forClass(List.class);
        verify(inscripcionRepository).updateAll(captor.capture());
        assertEquals(List.of(anulada, enEspera), captor.getValue(), "Ambos cambios se guardan juntos");
    }

    @Test
    @DisplayName("Un participante no puede anular la inscripción de otra persona")
    void anularInscripcionAjenaLanzaAccesoDenegado() {
        Inscripcion deOtro = new Inscripcion(taller, participante, EstadoInscripcion.INSCRITO);
        deOtro.setId(1L);
        when(inscripcionRepository.findById(1L)).thenReturn(Optional.of(deOtro));

        assertThrows(AccesoDenegadoException.class, () -> service.anular(1L, 999L, false));

        assertEquals(EstadoInscripcion.INSCRITO, deOtro.getEstado());
        verify(inscripcionRepository, never()).updateAll(anyList());
    }
}
