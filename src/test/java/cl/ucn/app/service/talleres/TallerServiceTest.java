package cl.ucn.app.service.talleres;

import cl.ucn.app.dto.talleres.NuevoTaller;
import cl.ucn.app.dto.talleres.PropuestaTaller;
import cl.ucn.app.exception.ReglaNegocioException;
import cl.ucn.app.model.Rol;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.model.talleres.EstadoTaller;
import cl.ucn.app.model.talleres.SalaTaller;
import cl.ucn.app.model.talleres.Taller;
import cl.ucn.app.repository.talleres.DocenteRepository;
import cl.ucn.app.repository.talleres.InscripcionRepository;
import cl.ucn.app.repository.talleres.SalaTallerRepository;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Pruebas unitarias de TallerService (RF2, RF3, salas, docentes, regla 3 días y propuestas). */
@ExtendWith(MockitoExtension.class)
class TallerServiceTest {

    /** "Hoy" fijo para que las pruebas no dependan de la fecha real. */
    private static final LocalDate HOY = LocalDate.of(2026, 12, 1);

    @Mock
    private TallerRepository tallerRepository;
    @Mock
    private SalaTallerRepository salaTallerRepository;
    @Mock
    private DocenteRepository docenteRepository;
    @Mock
    private InscripcionRepository inscripcionRepository;

    private TallerService tallerService;

    @BeforeEach
    void setUp() {
        Clock reloj = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneId.of("UTC"));
        tallerService = new TallerService(
                tallerRepository, salaTallerRepository, docenteRepository, inscripcionRepository, reloj);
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

    @Test
    @DisplayName("Si faltan 3 días o menos para el taller, es obligatorio asignar un docente")
    void registrarSinDocenteConTresDiasOMenosLanzaExcepcion() {
        NuevoTaller cercano = new NuevoTaller("Taller urgente", null, "ARTE",
                HOY.plusDays(3), LocalTime.of(10, 0), LocalTime.of(12, 0), "D1-024", 15, null, null);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> tallerService.registrar(cercano));

        assertTrue(ex.getMessage().contains("docente"));
        verify(tallerRepository, never()).save(any());
    }

    @Test
    @DisplayName("Al elegir una sala de capacidad fija (ej. D1-024), el cupo del taller toma los 15 cupos de la sala")
    void registrarConSalaFijaUsaCapacidadDeLaSala() {
        SalaTaller salaD1 = new SalaTaller("D1-024", "Pabellón D1", 15, 15, null);
        salaD1.setId(1L);
        when(salaTallerRepository.findById(1L)).thenReturn(Optional.of(salaD1));
        when(tallerRepository.save(any(Taller.class))).thenAnswer(inv -> inv.getArgument(0));

        NuevoTaller datosSala = new NuevoTaller("Diseño básico", null, "ARTE",
                HOY.plusDays(10), LocalTime.of(10, 0), LocalTime.of(12, 0), null, 99, 1L, null);

        Taller guardado = tallerService.registrar(datosSala);

        assertEquals(15, guardado.getCupoMaximo());
        assertEquals("D1-024", guardado.getLugar());
    }

    @Test
    @DisplayName("En Pabellón X (10–20 cupos), un cupo fuera del rango es rechazado")
    void registrarConSalaPabellonXFueraDeRangoLanzaExcepcion() {
        SalaTaller salaX = new SalaTaller("X-104", "Pabellón X", 10, 20, null);
        salaX.setId(2L);
        when(salaTallerRepository.findById(2L)).thenReturn(Optional.of(salaX));

        NuevoTaller fueraDeRango = new NuevoTaller("Robótica", null, "TECNOLOGIA",
                HOY.plusDays(10), LocalTime.of(10, 0), LocalTime.of(12, 0), null, 25, 2L, null);

        assertThrows(ReglaNegocioException.class, () -> tallerService.registrar(fueraDeRango));
        verify(tallerRepository, never()).save(any());
    }

    @Test
    @DisplayName("Con SIN SALA ASIGNADA, el taller queda sin límite de cupos (espacio abierto)")
    void registrarConSinSalaAsignadaDejaCupoSinLimite() {
        SalaTaller sinSala = new SalaTaller("SIN SALA ASIGNADA", "Otras salas", null, null, "Aire libre");
        sinSala.setId(3L);
        when(salaTallerRepository.findById(3L)).thenReturn(Optional.of(sinSala));
        when(tallerRepository.save(any(Taller.class))).thenAnswer(inv -> inv.getArgument(0));

        NuevoTaller abierto = new NuevoTaller("Volleyball recreativo", null, "DEPORTE",
                HOY.plusDays(10), LocalTime.of(15, 0), LocalTime.of(17, 0), "Zona de volleyball", null, 3L, null);

        Taller guardado = tallerService.registrar(abierto);

        assertTrue(guardado.esSinLimiteCupo());
        assertNull(guardado.getCupoMaximo());
        assertTrue(guardado.getLugar().contains("SIN SALA ASIGNADA"));
    }

    @Test
    @DisplayName("Un docente puede proponer un taller (queda PENDIENTE) y el admin lo aprueba con su planificación")
    void docenteProponeTallerYAdminLoAprueba() {
        Usuario docente = new Usuario("Docente Demo", "docente@sigu.cl", "clave", true, new Rol("DOCENTE"));
        SalaTaller salaG4 = new SalaTaller("G4-015", "Pabellón G4", 20, 20, null);
        salaG4.setId(4L);

        when(docenteRepository.findDocenteById(2L)).thenReturn(Optional.of(docente));
        when(tallerRepository.save(any(Taller.class))).thenAnswer(inv -> {
            Taller t = inv.getArgument(0);
            if (t.getId() == null) t.setId(50L);
            return t;
        });

        Taller propuesta = tallerService.proponer(2L, new PropuestaTaller("Python desde cero", "tecnologia", "Nivel inicial"));
        assertEquals(EstadoTaller.PENDIENTE, propuesta.getEstado());
        assertEquals("TECNOLOGIA", propuesta.getCategoria());

        when(tallerRepository.findById(50L)).thenReturn(Optional.of(propuesta));
        when(salaTallerRepository.findById(4L)).thenReturn(Optional.of(salaG4));

        NuevoTaller planAdmin = new NuevoTaller("Python desde cero (Edición 1)", "Ajustado por admin", "TECNOLOGIA",
                HOY.plusDays(5), LocalTime.of(14, 0), LocalTime.of(16, 0), null, 20, 4L, 2L);
        Taller publicado = tallerService.aprobarPropuesta(50L, planAdmin);

        assertEquals(EstadoTaller.ACTIVO, publicado.getEstado());
        assertEquals(20, publicado.getCupoMaximo());
        assertEquals(docente, publicado.getDocente());
    }

    @Test
    @DisplayName("El administrador puede cancelar un taller y su estado pasa a CANCELADO")
    void cancelarTallerCambiaEstadoACancelado() {
        Taller activo = new Taller("Taller demo", null, "ARTE", HOY.plusDays(10),
                LocalTime.of(10, 0), LocalTime.of(12, 0), "D1-024", 15);
        activo.setId(9L);
        when(tallerRepository.findById(9L)).thenReturn(Optional.of(activo));
        when(tallerRepository.save(any(Taller.class))).thenAnswer(inv -> inv.getArgument(0));

        Taller cancelado = tallerService.cancelar(9L);

        assertEquals(EstadoTaller.CANCELADO, cancelado.getEstado());
    }

    @Test
    @DisplayName("No se puede cancelar un taller que ya está cancelado")
    void cancelarTallerYaCanceladoLanzaExcepcion() {
        Taller yaCancelado = new Taller("Taller demo", null, "ARTE", HOY.plusDays(10),
                LocalTime.of(10, 0), LocalTime.of(12, 0), "D1-024", 15);
        yaCancelado.setId(9L);
        yaCancelado.setEstado(EstadoTaller.CANCELADO);
        when(tallerRepository.findById(9L)).thenReturn(Optional.of(yaCancelado));

        assertThrows(ReglaNegocioException.class, () -> tallerService.cancelar(9L));
        verify(tallerRepository, never()).save(any());
    }
}
