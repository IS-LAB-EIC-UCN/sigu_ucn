package cl.ucn.app.service.talleres.reglas;

import cl.ucn.app.exception.ReglaNegocioException;
import cl.ucn.app.model.Rol;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.model.talleres.EstadoInscripcion;
import cl.ucn.app.model.talleres.EstadoTaller;
import cl.ucn.app.model.talleres.Inscripcion;
import cl.ucn.app.model.talleres.Taller;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pruebas unitarias de las reglas de inscripción RN2 (duplicado) y RN4 (solapamiento, RF10). */
class ReglasInscripcionTest {

    private static final LocalDate DIA = LocalDate.of(2026, 12, 10);
    private static final LocalDate HOY = LocalDate.of(2026, 12, 1);
    private final Usuario participante = new Usuario("Ana Pérez", "ana@sigu.cl", "secreta", true, null);

    private static Taller taller(long id, String nombre, int horaInicio, int horaFin) {
        Taller t = new Taller(nombre, null, "TECNOLOGIA", DIA,
                LocalTime.of(horaInicio, 0), LocalTime.of(horaFin, 0), null, 10);
        t.setId(id);
        return t;
    }

    private SolicitudInscripcion solicitud(Taller nuevo, Inscripcion... vigentes) {
        return new SolicitudInscripcion(nuevo, participante, List.of(vigentes), HOY);
    }

    @Test
    @DisplayName("RN2: si ya está en la lista de espera del mismo taller, no puede volver a inscribirse")
    void duplicadoEnListaDeEsperaEsRechazado() {
        Taller oratoria = taller(1, "Oratoria", 10, 12);
        Inscripcion enEspera = new Inscripcion(oratoria, participante, EstadoInscripcion.EN_ESPERA);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> new ReglaSinDuplicado().validar(solicitud(oratoria, enEspera)));

        assertTrue(ex.getMessage().contains("lista de espera"));
    }

    @Test
    @DisplayName("RN4: un taller de 11 a 13 se cruza con uno de 10 a 12 el mismo día")
    void horarioSolapadoEsRechazado() {
        Inscripcion vigente = new Inscripcion(taller(1, "Oratoria", 10, 12), participante, EstadoInscripcion.INSCRITO);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> new ReglaSinSolapamiento().validar(solicitud(taller(2, "Git", 11, 13), vigente)));

        assertTrue(ex.getMessage().contains("Oratoria"));
    }

    @Test
    @DisplayName("RN4: un taller que empieza justo cuando termina otro (12:00) no se considera solapado")
    void horarioContiguoEsPermitido() {
        Inscripcion vigente = new Inscripcion(taller(1, "Oratoria", 10, 12), participante, EstadoInscripcion.INSCRITO);

        assertDoesNotThrow(() -> new ReglaSinSolapamiento().validar(solicitud(taller(3, "Yoga", 12, 13), vigente)));
    }

    @Test
    @DisplayName("Un docente no puede inscribirse como estudiante en un taller")
    void docenteNoPuedeInscribirseEnTaller() {
        Usuario docente = new Usuario("Profe Demo", "docente@sigu.cl", "clave", true, new Rol("DOCENTE"));
        SolicitudInscripcion sol = new SolicitudInscripcion(taller(1, "Oratoria", 10, 12), docente, List.of(), HOY);

        assertThrows(ReglaNegocioException.class, () -> new ReglaSoloEstudiante().validar(sol));
    }

    @Test
    @DisplayName("Un administrador no puede inscribirse como estudiante en un taller")
    void adminNoPuedeInscribirseEnTaller() {
        Usuario admin = new Usuario("Admin Demo", "admin@sigu.cl", "clave", true, new Rol("ADMIN"));
        SolicitudInscripcion sol = new SolicitudInscripcion(taller(1, "Oratoria", 10, 12), admin, List.of(), HOY);

        assertThrows(ReglaNegocioException.class, () -> new ReglaSoloEstudiante().validar(sol));
    }

    @Test
    @DisplayName("Un estudiante sí cumple la regla de rol para inscribirse")
    void estudianteSiPuedeInscribirse() {
        Usuario estudiante = new Usuario("Ana Pérez", "ana@sigu.cl", "clave", true, new Rol("ESTUDIANTE"));
        SolicitudInscripcion sol = new SolicitudInscripcion(taller(1, "Oratoria", 10, 12), estudiante, List.of(), HOY);

        assertDoesNotThrow(() -> new ReglaSoloEstudiante().validar(sol));
    }

    @Test
    @DisplayName("Un taller cancelado no bloquea por solapamiento la inscripción en otro taller")
    void tallerCanceladoNoGeneraConflictoDeHorario() {
        Taller cancelado = taller(1, "Oratoria", 10, 12);
        cancelado.setEstado(EstadoTaller.CANCELADO);
        Inscripcion previa = new Inscripcion(cancelado, participante, EstadoInscripcion.INSCRITO);

        assertDoesNotThrow(() -> new ReglaSinSolapamiento().validar(solicitud(taller(2, "Git", 11, 13), previa)));
    }
}
