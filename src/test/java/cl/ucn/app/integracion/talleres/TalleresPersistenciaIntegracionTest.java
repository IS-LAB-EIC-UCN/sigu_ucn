package cl.ucn.app.integracion.talleres;

import cl.ucn.app.config.JPAUtil;
import cl.ucn.app.dto.talleres.NuevoParticipante;
import cl.ucn.app.dto.talleres.NuevoTaller;
import cl.ucn.app.dto.talleres.ResultadoAnulacion;
import cl.ucn.app.dto.talleres.ResultadoInscripcion;
import cl.ucn.app.dto.talleres.TallerResumen;
import cl.ucn.app.exception.ReglaNegocioException;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.model.talleres.EstadoInscripcion;
import cl.ucn.app.model.talleres.Inscripcion;
import cl.ucn.app.model.talleres.Taller;
import cl.ucn.app.repository.UsuarioRepository;
import cl.ucn.app.repository.talleres.JpaDocenteRepository;
import cl.ucn.app.repository.talleres.JpaInscripcionRepository;
import cl.ucn.app.repository.talleres.JpaParticipanteRepository;
import cl.ucn.app.repository.talleres.JpaRegistroParticipanteRepository;
import cl.ucn.app.repository.talleres.JpaSalaTallerRepository;
import cl.ucn.app.repository.talleres.JpaTallerRepository;
import cl.ucn.app.service.talleres.InscripcionService;
import cl.ucn.app.service.talleres.ParticipanteService;
import cl.ucn.app.service.talleres.PoliticaCupo;
import cl.ucn.app.service.talleres.TallerService;
import cl.ucn.app.service.talleres.reglas.ReglaSinDuplicado;
import cl.ucn.app.service.talleres.reglas.ReglaSinSolapamiento;
import cl.ucn.app.service.talleres.reglas.ReglaSoloEstudiante;
import cl.ucn.app.service.talleres.reglas.ReglaTallerAbierto;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de integración del módulo de talleres contra PostgreSQL real (Hibernate + JPA, sin mocks).
 *
 * Requisitos: base levantada con "docker compose up -d" y las migraciones G3_V001 y G3_V002 aplicadas.
 * Si la base no está disponible, las pruebas se OMITEN (no fallan) y lo indican en el reporte.
 *
 * Cada prueba crea sus propios datos con el prefijo "IT-" (talleres) y "it." (correos)
 * y los borra al terminar, así que no ensucian los datos de prueba del sistema.
 */
class TalleresPersistenciaIntegracionTest {

    private static final String DOMINIO_CORREO = "@test.sigu";

    private final JpaTallerRepository tallerRepository = new JpaTallerRepository();
    private final JpaInscripcionRepository inscripcionRepository = new JpaInscripcionRepository();
    private final Clock reloj = Clock.systemDefaultZone();

    private TallerService tallerService;
    private InscripcionService inscripcionService;
    private ParticipanteService participanteService;

    @BeforeAll
    static void verificarBaseDeDatos() {
        boolean disponible;
        try {
            EntityManager em = JPAUtil.getEntityManager();
            try {
                em.createNativeQuery("SELECT COUNT(*) FROM talleres").getSingleResult();
                disponible = true;
            } finally {
                em.close();
            }
        } catch (RuntimeException e) {
            disponible = false;
            // Se muestra la causa en la consola para saber por qué se omiten las pruebas
            Throwable causa = e;
            while (causa.getCause() != null) {
                causa = causa.getCause();
            }
            System.err.println("[IT] No se pudo usar la base de datos: " + e + " | causa: " + causa);
        }
        Assumptions.assumeTrue(disponible,
                "PostgreSQL no está disponible o faltan las migraciones G3: se omiten las pruebas de integración.");
    }

    @BeforeEach
    void setUp() {
        tallerService = new TallerService(
                tallerRepository, new JpaSalaTallerRepository(), new JpaDocenteRepository(), inscripcionRepository, reloj);
        participanteService = new ParticipanteService(new JpaRegistroParticipanteRepository());
        inscripcionService = new InscripcionService(
                inscripcionRepository,
                tallerRepository,
                new JpaParticipanteRepository(new UsuarioRepository()),
                List.of(new ReglaSoloEstudiante(), new ReglaTallerAbierto(), new ReglaSinDuplicado(), new ReglaSinSolapamiento()),
                new PoliticaCupo(),
                reloj);
        limpiarDatosDePrueba();
    }

    @AfterEach
    void limpiarDatosDePrueba() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            em.createNativeQuery("DELETE FROM inscripciones WHERE taller_id IN (SELECT id FROM talleres WHERE nombre LIKE 'IT-%') "
                    + "OR usuario_id IN (SELECT id FROM usuarios WHERE correo LIKE '%" + DOMINIO_CORREO + "')").executeUpdate();
            em.createNativeQuery("DELETE FROM talleres WHERE nombre LIKE 'IT-%'").executeUpdate();
            em.createNativeQuery("DELETE FROM usuarios WHERE correo LIKE '%" + DOMINIO_CORREO + "'").executeUpdate();
            em.getTransaction().commit();
        } finally {
            em.close();
        }
    }

    // ---------- datos de apoyo ----------

    private static String unico() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private Usuario nuevoParticipante(String nombre) {
        return participanteService.registrar(
                new NuevoParticipante(nombre, "it." + unico() + DOMINIO_CORREO, "clave123"));
    }

    private Taller nuevoTaller(String categoria, int cupo, int horaInicio, int horaFin) {
        return tallerService.registrar(new NuevoTaller("IT-" + unico(), "Taller de prueba de integración",
                categoria, LocalDate.now(reloj).plusDays(30),
                LocalTime.of(horaInicio, 0), LocalTime.of(horaFin, 0), "Sala de pruebas", cupo));
    }

    // ---------- pruebas ----------

    @Test
    @DisplayName("IT1 (RF2, RF8, RF9): un taller registrado se guarda y aparece al filtrar por su categoría, con sus conteos")
    void registrarTallerYConsultarConFiltro() {
        String categoria = "ITCAT" + unico().toUpperCase();
        Taller creado = nuevoTaller(categoria, 15, 9, 11);

        List<TallerResumen> resultado = tallerRepository.buscarDisponibles(LocalDate.now(reloj), categoria, null);

        assertEquals(1, resultado.size());
        TallerResumen resumen = resultado.get(0);
        assertEquals(creado.getId(), resumen.id());
        assertEquals(15, resumen.cupoMaximo());
        assertEquals(0L, resumen.inscritos());
        assertEquals(15L, resumen.cuposDisponibles());
    }

    @Test
    @DisplayName("IT2 (RN2): el índice único de la base impide guardar dos inscripciones vigentes del mismo participante en un taller")
    void indiceUnicoImpideDuplicadoVigente() {
        Taller taller = nuevoTaller("TECNOLOGIA", 5, 9, 11);
        Usuario participante = nuevoParticipante("Participante Duplicado");
        inscripcionRepository.save(new Inscripcion(taller, participante, EstadoInscripcion.INSCRITO));

        assertThrows(RuntimeException.class, () ->
                inscripcionRepository.save(new Inscripcion(taller, participante, EstadoInscripcion.EN_ESPERA)));
        assertEquals(1, inscripcionRepository.findVigentesByUsuario(participante.getId()).size());
    }

    @Test
    @DisplayName("IT3 (RF4, RF5, RF7): flujo completo: cupo lleno, lista de espera y promoción automática al anular")
    void flujoCompletoListaDeEsperaYPromocion() {
        Taller taller = nuevoTaller("HABILIDADES", 1, 15, 17);
        Usuario primero = nuevoParticipante("Primera Persona");
        Usuario segundo = nuevoParticipante("Segunda Persona");

        ResultadoInscripcion r1 = inscripcionService.inscribir(taller.getId(), primero.getId());
        ResultadoInscripcion r2 = inscripcionService.inscribir(taller.getId(), segundo.getId());
        assertEquals(EstadoInscripcion.INSCRITO, r1.estado());
        assertEquals(EstadoInscripcion.EN_ESPERA, r2.estado());
        assertEquals(1, r2.posicionEspera());

        ResultadoAnulacion anulacion = inscripcionService.anular(r1.inscripcionId(), primero.getId(), false);

        assertTrue(anulacion.huboPromocion());
        assertEquals("Segunda Persona", anulacion.promovidoNombre());
        List<Inscripcion> inscritos = inscripcionRepository.findByTallerAndEstado(taller.getId(), EstadoInscripcion.INSCRITO);
        assertEquals(1, inscritos.size());
        assertEquals(segundo.getId(), inscritos.get(0).getUsuario().getId());
        assertEquals(0L, inscripcionRepository.countByTallerAndEstado(taller.getId(), EstadoInscripcion.EN_ESPERA));
        assertEquals(EstadoInscripcion.ANULADA,
                inscripcionRepository.findById(r1.inscripcionId()).orElseThrow().getEstado());
    }

    @Test
    @DisplayName("IT4 (RF10, RN4): con datos guardados en la base, se rechaza inscribirse en un taller con horario cruzado")
    void solapamientoDetectadoConDatosPersistidos() {
        Taller manana = nuevoTaller("TECNOLOGIA", 10, 10, 12);
        Taller cruzado = nuevoTaller("ARTE", 10, 11, 13);
        Usuario participante = nuevoParticipante("Persona Ocupada");
        inscripcionService.inscribir(manana.getId(), participante.getId());

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> inscripcionService.inscribir(cruzado.getId(), participante.getId()));

        assertTrue(ex.getMessage().contains(manana.getNombre()));
        assertEquals(0L, inscripcionRepository.countByTallerAndEstado(cruzado.getId(), EstadoInscripcion.INSCRITO));
    }

    @Test
    @DisplayName("IT5 (RF1): un participante registrado queda guardado con rol ESTUDIANTE y su correo no se puede repetir")
    void registroDeParticipantePersisteYRechazaCorreoRepetido() {
        Usuario creado = nuevoParticipante("Nueva Participante");

        assertTrue(participanteService.listarParticipantes().stream()
                .anyMatch(u -> u.getId().equals(creado.getId()) && "ESTUDIANTE".equals(u.getRol().getNombre())));
        assertThrows(ReglaNegocioException.class, () -> participanteService.registrar(
                new NuevoParticipante("Otra Persona", creado.getCorreo().toUpperCase(), "clave123")));
    }
}
