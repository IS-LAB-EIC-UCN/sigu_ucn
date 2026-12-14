package cl.ucn.app.integration;

import cl.ucn.app.config.JpaTransaccion;
import cl.ucn.app.dto.TutoriaFiltro;
import cl.ucn.app.dto.TutoriaForm;
import cl.ucn.app.model.Asignatura;
import cl.ucn.app.model.EstadoInscripcion;
import cl.ucn.app.model.Estudiante;
import cl.ucn.app.model.InscripcionTutoria;
import cl.ucn.app.model.Rol;
import cl.ucn.app.model.Tutor;
import cl.ucn.app.model.Tutoria;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.repository.EstudianteRepository;
import cl.ucn.app.repository.EstudianteRepositoryImpl;
import cl.ucn.app.repository.InscripcionTutoriaRepository;
import cl.ucn.app.repository.InscripcionTutoriaRepositoryImpl;
import cl.ucn.app.repository.TutorRepositoryImpl;
import cl.ucn.app.repository.TutoriaRepository;
import cl.ucn.app.repository.TutoriaRepositoryImpl;
import cl.ucn.app.service.AgendaService;
import cl.ucn.app.service.GestionTutoriaService;
import cl.ucn.app.service.ReservaTutoriaService;
import cl.ucn.app.service.TutoriaService;
import cl.ucn.app.service.TutoriaValidacionException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@Tag("integration")
class TutoriasIntegrationTest {

    private final EstudianteRepository estudianteRepository = new EstudianteRepositoryImpl();
    private final TutoriaRepository tutoriaRepository = new TutoriaRepositoryImpl();
    private final InscripcionTutoriaRepository inscripcionRepository = new InscripcionTutoriaRepositoryImpl();
    private final JpaTransaccion transaccion = new JpaTransaccion();
    // Igual que TutoriaRoutes: las implementaciones JPA se inyectan por constructor.
    private final TutoriaService tutoriaService = new TutoriaService(
            tutoriaRepository, new TutorRepositoryImpl(), transaccion, Clock.systemDefaultZone());
    private final ReservaTutoriaService reservaService = new ReservaTutoriaService(
            tutoriaRepository, inscripcionRepository, estudianteRepository, transaccion,
            Clock.systemDefaultZone());

    private Long asignaturaId;
    private Long usuarioTutoraId;
    private Long usuarioBrunoId;
    private Long usuarioCarlaId;
    private Long usuarioTomasId;
    private LocalDate fecha;

    @BeforeEach
    void prepararDatos() {
        fecha = LocalDate.now().plusDays(10);
        String codigo = "INT-" + UUID.randomUUID().toString().substring(0, 12);
        new JpaTransaccion().ejecutarSinResultado(em -> {
            Rol rol = em.createQuery("SELECT r FROM Rol r WHERE r.nombre = 'ESTUDIANTE'", Rol.class)
                    .getSingleResult();
            Asignatura asignatura = new Asignatura(codigo, "Asignatura de integración", "Pruebas", 1);
            em.persist(asignatura);
            usuarioTutoraId = crearEstudiante(em, rol, asignatura, "Ana", true);
            usuarioBrunoId = crearEstudiante(em, rol, asignatura, "Bruno", false);
            usuarioCarlaId = crearEstudiante(em, rol, asignatura, "Carla", false);
            usuarioTomasId = crearEstudiante(em, rol, asignatura, "Tomás", true);
            asignaturaId = asignatura.getId();
        });
    }

    private Long crearEstudiante(EntityManager em, Rol rol, Asignatura asignatura, String nombre, boolean esTutor) {
        String correo = UUID.randomUUID() + "@alumnos.ucn.cl";
        Usuario usuario = new Usuario(nombre, correo, UUID.randomUUID().toString(), true, rol);
        em.persist(usuario);
        Estudiante estudiante = new Estudiante(correo, nombre, "Pruebas", 1);
        estudiante.setUsuario(usuario);
        estudiante.getAsignaturasCursadas().add(asignatura);
        em.persist(estudiante);
        if (esTutor) {
            em.persist(new Tutor(estudiante, Set.of(asignatura)));
        }
        return usuario.getId();
    }

    @AfterEach
    void limpiarDatos() {
        if (asignaturaId == null) {
            return;
        }
        new JpaTransaccion().ejecutarSinResultado(em -> {
            ejecutar(em, "DELETE FROM tut_inscripciones WHERE tutoria_id IN "
                    + "(SELECT id FROM tut_tutorias WHERE asignatura_id = :id)");
            ejecutar(em, "DELETE FROM tut_tutorias WHERE asignatura_id = :id");
            ejecutar(em, "DELETE FROM tut_asignaturas WHERE id = :id");
            List<Long> usuarios = List.of(usuarioTutoraId, usuarioBrunoId, usuarioCarlaId, usuarioTomasId);
            em.createQuery("DELETE FROM Tutor t WHERE t.estudiante.id IN "
                            + "(SELECT e.id FROM Estudiante e WHERE e.usuario.id IN :ids)")
                    .setParameter("ids", usuarios).executeUpdate();
            em.createQuery("DELETE FROM Estudiante e WHERE e.usuario.id IN :ids")
                    .setParameter("ids", usuarios).executeUpdate();
            em.createQuery("DELETE FROM Usuario u WHERE u.id IN :ids")
                    .setParameter("ids", usuarios).executeUpdate();
        });
    }

    @Test
    void persisteAsignaturaTutorYTutoriaYLaRecuperaConFiltros() {
        Tutoria publicada = tutoriaService.publicar(usuarioTutoraId, formulario("2"));

        assertNotNull(publicada.getId());

        List<Tutoria> porAsignatura = tutoriaRepository.buscarDisponibles(
                new TutoriaFiltro(asignaturaId, null, null));
        assertEquals(1, porAsignatura.size());
        assertEquals(publicada.getId(), porAsignatura.get(0).getId());
        assertEquals("Ana", porAsignatura.get(0).getTutor().getEstudiante().getNombre());

        Long tutorId = publicada.getTutor().getId();
        assertEquals(1, tutoriaRepository.buscarDisponibles(new TutoriaFiltro(asignaturaId, tutorId, fecha)).size());
        assertEquals(0, tutoriaRepository.buscarDisponibles(
                new TutoriaFiltro(asignaturaId, null, fecha.plusDays(1))).size());
        assertEquals(1, tutoriaRepository.findByTutorId(tutorId).stream()
                .filter(t -> t.getId().equals(publicada.getId())).count());
    }

    @Test
    void impideCrucesAlPublicarYReservarComoEstudianteTutor() {
        Tutoria sesion = tutoriaService.publicar(usuarioTutoraId, formulario("2"));

        // El servicio detecta el cruce y lo informa como error de negocio
        // (el índice único ux_tut_tutorias_franja_publicada es la barrera final en la base).
        TutoriaValidacionException error = assertThrows(TutoriaValidacionException.class,
                () -> tutoriaService.publicar(usuarioTutoraId, formulario("2")));
        assertEquals("horaInicio", error.getCampo());

        InscripcionTutoria reserva = reservaService.reservar(usuarioTomasId, sesion.getId());
        assertThrows(TutoriaValidacionException.class, () -> tutoriaService.publicar(usuarioTomasId, formulario("2")));
        reservaService.cancelar(usuarioTomasId, reserva.getId(), "Cambio de horario");
        Tutoria otraSesion = tutoriaService.publicar(usuarioTomasId, formulario("2"));
        TutoriaValidacionException cruce = assertThrows(TutoriaValidacionException.class,
                () -> reservaService.reservar(usuarioTutoraId, otraSesion.getId()));
        assertTrue(cruce.getMessage().contains("se cruza"));
        assertEquals("Cambio de horario", inscripcionRepository.findById(reserva.getId()).orElseThrow()
                .getMotivoCancelacion());
    }

    @Test
    void reservaYVerificaCupoEInscripcionEnLaBase() {
        Tutoria tutoria = tutoriaService.publicar(usuarioTutoraId, formulario("1"));

        InscripcionTutoria inscripcion = reservaService.reservar(usuarioBrunoId, tutoria.getId());

        assertNotNull(inscripcion.getId());
        assertEquals(EstadoInscripcion.RESERVADA, inscripcion.getEstado());
        assertEquals(1, inscripcionRepository.contarActivasPorTutoria(tutoria.getId()));
        assertTrue(reservaService.tieneReservaActiva(usuarioBrunoId, tutoria.getId()));

        // Con capacidad 1 el cupo ya está agotado para otro estudiante.
        TutoriaValidacionException sinCupo = assertThrows(TutoriaValidacionException.class,
                () -> reservaService.reservar(usuarioCarlaId, tutoria.getId()));
        assertEquals("La tutoría no tiene cupos disponibles.", sinCupo.getMessage());
        assertEquals(1, inscripcionRepository.contarActivasPorTutoria(tutoria.getId()),
                "una reserva rechazada no debe dejar inscripciones parciales");
    }

    @Test
    void rechazaUnaReservaDuplicadaPorRestriccionUnica() {
        Tutoria tutoria = tutoriaService.publicar(usuarioTutoraId, formulario("5"));
        Estudiante bruno = estudianteRepository.findByUsuarioId(usuarioBrunoId).orElseThrow();

        inscripcionRepository.save(new InscripcionTutoria(tutoria, bruno));

        // Saltándose el servicio, el índice único parcial ux_tut_inscripciones_activa debe rechazarla.
        assertThrows(PersistenceException.class,
                () -> inscripcionRepository.save(new InscripcionTutoria(tutoria, bruno)));

        assertEquals(1, inscripcionRepository.contarActivasPorTutoria(tutoria.getId()));
    }

    @Test
    void registraAsistenciaYRecuperaElHistorialDeAmbosPerfiles() {
        Tutoria sesion = tutoriaService.publicar(usuarioTutoraId, formulario("2"));
        Long tutorId = sesion.getTutor().getId();
        Long bruno = reservaService.reservar(usuarioBrunoId, sesion.getId()).getId();
        Long carla = reservaService.reservar(usuarioCarlaId, sesion.getId()).getId();
        ZoneId zona = ZoneId.systemDefault();
        Clock fin = Clock.fixed(sesion.getFin().atZone(zona).toInstant(), zona);
        GestionTutoriaService gestion = new GestionTutoriaService(tutoriaRepository, inscripcionRepository,
                new JpaTransaccion(), fin);
        AgendaService agenda = new AgendaService(estudianteRepository, inscripcionRepository, tutoriaRepository);

        assertThrows(TutoriaValidacionException.class,
                () -> gestion.registrarAsistencia(tutorId, sesion.getId(), Map.of(bruno, true)));
        assertNull(inscripcionRepository.findById(bruno).orElseThrow().getAsistio());

        gestion.registrarAsistencia(tutorId, sesion.getId(), Map.of(bruno, true, carla, false));
        assertTrue(gestion.consultarAsistencia(tutorId, sesion.getId()).realizada());
        assertFalse(inscripcionRepository.findById(carla).orElseThrow().getAsistio());
        assertTrue(agenda.publicaciones(tutorId, true, sesion.getFin()).stream().anyMatch(t -> t.id().equals(sesion.getId())));
        assertTrue(agenda.reservas(usuarioBrunoId, true, sesion.getFin()).stream()
                .anyMatch(r -> r.id().equals(bruno) && r.inscripcion().getAsistio()));
        assertFalse(agenda.reservas(usuarioBrunoId, false, sesion.getFin()).stream()
                .anyMatch(r -> r.id().equals(bruno)));
    }

    @Test
    void alTerminarSinReservasLaTutoriaPasaAlHistorialSinRegistrarAsistencia() {
        Tutoria sesion = tutoriaService.publicar(usuarioTutoraId, formulario("1"));
        Long tutorId = sesion.getTutor().getId();
        AgendaService agenda = new AgendaService(estudianteRepository, inscripcionRepository, tutoriaRepository);
        InscripcionTutoria reserva = reservaService.reservar(usuarioBrunoId, sesion.getId());

        assertEquals("Asistencia pendiente",
                agenda.publicaciones(tutorId, false, sesion.getFin()).getFirst().estadoAgenda(sesion.getFin()));
        reservaService.cancelar(usuarioBrunoId, reserva.getId(), null);

        assertEquals(1, agenda.publicaciones(tutorId, false, sesion.getInicio()).size());
        assertTrue(agenda.publicaciones(tutorId, false, sesion.getFin()).isEmpty());
        assertEquals("Finalizada sin inscritos",
                agenda.publicaciones(tutorId, true, sesion.getFin()).getFirst().estadoAgenda(sesion.getFin()));
        assertNull(inscripcionRepository.findById(reserva.getId()).orElseThrow().getAsistio());
    }

    @Test
    void dosReservasSimultaneasNoPuedenOcuparElUltimoCupo() throws Exception {
        Long tutoriaId = tutoriaService.publicar(usuarioTutoraId, formulario("1")).getId();
        CyclicBarrier inicio = new CyclicBarrier(2);
        try (var ejecutor = Executors.newFixedThreadPool(2)) {
            var bruno = ejecutor.submit(() -> intentarReserva(usuarioBrunoId, tutoriaId, inicio));
            var carla = ejecutor.submit(() -> intentarReserva(usuarioCarlaId, tutoriaId, inicio));
            assertNotEquals(bruno.get(10, TimeUnit.SECONDS), carla.get(10, TimeUnit.SECONDS));
        }
        assertEquals(1, inscripcionRepository.contarActivasPorTutoria(tutoriaId));
    }

    private boolean intentarReserva(Long usuarioId, Long tutoriaId, CyclicBarrier inicio) throws Exception {
        inicio.await(5, TimeUnit.SECONDS);
        try {
            reservaService.reservar(usuarioId, tutoriaId);
            return true;
        } catch (TutoriaValidacionException e) {
            assertEquals("La tutoría no tiene cupos disponibles.", e.getMessage());
            return false;
        }
    }

    private TutoriaForm formulario(String capacidad) {
        return new TutoriaForm(String.valueOf(asignaturaId), fecha.toString(), "10:00", "11:00",
                "PRESENCIAL", "INT-1", capacidad);
    }

    private void ejecutar(EntityManager em, String sql) {
        em.createNativeQuery(sql).setParameter("id", asignaturaId).executeUpdate();
    }
}
