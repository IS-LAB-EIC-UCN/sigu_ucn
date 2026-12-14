package cl.ucn.app.integracion.soporte;

import cl.ucn.app.config.JPAUtil;
import cl.ucn.app.model.Rol;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.model.soporte.EstadoTicket;
import cl.ucn.app.model.soporte.HistorialDetalle;
import cl.ucn.app.model.soporte.PrioridadTicket;
import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.repository.UsuarioRepository;
import cl.ucn.app.routes.soporte.ModuloSoporte;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@Tag("integracion")
class SoporteIntegracionTest {

    private static boolean baseDisponible;

    private final ModuloSoporte modulo = ModuloSoporte.conJpa();
    private final UsuarioRepository usuarios = new UsuarioRepository();
    private final List<Long> usuariosCreados = new ArrayList<>();

    private Usuario solicitante;
    private Usuario tecnico;
    private Usuario otroSolicitante;
    private Long adminId;

    @BeforeAll
    static void verificarBase() {
        try {
            EntityManager em = JPAUtil.getEntityManager();
            try {
                em.createNativeQuery("SELECT 1 FROM tickets LIMIT 1").getResultList();
                baseDisponible = true;
            } finally {
                em.close();
            }
        } catch (RuntimeException e) {
            baseDisponible = false;
        }
    }

    @BeforeEach
    void prepararUsuarios() {
        assumeTrue(baseDisponible, "PostgreSQL no disponible: ejecute docker compose up -d");
        solicitante = crearUsuario("Solicitante IT", "ESTUDIANTE");
        otroSolicitante = crearUsuario("Otro Solicitante IT", "ESTUDIANTE");
        tecnico = crearUsuario("Tecnico IT", "TECNICO");
        adminId = crearUsuario("Admin IT", "ADMIN").getId();
    }

    @AfterEach
    void limpiar() {
        if (!baseDisponible || usuariosCreados.isEmpty()) {
            return;
        }
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            em.createNativeQuery("DELETE FROM tickets WHERE usuario_id IN (:ids) OR tecnico_id IN (:ids)")
                    .setParameter("ids", usuariosCreados).executeUpdate();
            em.createNativeQuery("DELETE FROM usuarios WHERE id IN (:ids)")
                    .setParameter("ids", usuariosCreados).executeUpdate();
            em.getTransaction().commit();
        } finally {
            em.close();
        }
    }

    @Test
    @DisplayName("HU01: crear ticket lo persiste en CREADO con su primera entrada de historial")
    void crearTicketPersisteEstadoEHistorial() {
        Ticket ticket = modulo.creacion().crearTicket("Proyector sin imagen", "La sala B203 no proyecta", solicitante.getId());

        assertNotNull(ticket.getId());
        assertEquals("CREADO", estadoEnBase(ticket.getId()));

        List<HistorialDetalle> historial = modulo.historial().listarHistorial(ticket.getId(), solicitante.getId());
        assertEquals(1, historial.size());
        assertEquals("CREADO", historial.get(0).estadoNuevo());
    }

    @Test
    @DisplayName("RN09: un tecnico no puede abrir tickets y el rechazo no deja filas en la base")
    void tecnicoNoPuedeCrearTicket() {
        long antes = contarTickets();

        assertThrows(SecurityException.class,
                () -> modulo.creacion().crearTicket("Prueba", "Ticket de un tecnico", tecnico.getId()));

        assertEquals(antes, contarTickets());
    }

    @Test
    @DisplayName("Flujo critico: asignar, resolver, clasificar, priorizar y cerrar queda persistido")
    void flujoCompletoHastaCierre() {
        Long id = modulo.creacion().crearTicket("Sin acceso a correo", "No puedo entrar al correo", solicitante.getId()).getId();

        modulo.asignacion().asignarTecnico(id, tecnico.getId(), adminId);
        modulo.resolucion().iniciarResolucion(id, tecnico.getId());
        modulo.clasificacion().clasificarTicket(id, primeraCategoriaId(), tecnico.getId());
        modulo.clasificacion().definirPrioridad(id, PrioridadTicket.ALTA, tecnico.getId());
        modulo.resolucion().cerrarTicket(id, tecnico.getId(), "Se restablecio la clave");

        Object[] fila = filaTicket(id);
        assertEquals("CERRADO", fila[0]);
        assertEquals("Se restablecio la clave", fila[1]);
        assertNotNull(fila[2], "fecha_cierre debe quedar registrada");
        assertEquals("ALTA", fila[3]);

        List<HistorialDetalle> historial = modulo.historial().listarHistorial(id, solicitante.getId());
        assertEquals(7, historial.size());
        assertEquals("CERRADO", historial.get(historial.size() - 1).estadoNuevo());
    }

    @Test
    @DisplayName("RN04 y RN07: no se comenta un ticket cerrado ni se accede a tickets ajenos")
    void reglasDeComentariosSobreBaseReal() {
        Long id = modulo.creacion().crearTicket("Impresora", "No imprime", solicitante.getId()).getId();
        modulo.asignacion().asignarTecnico(id, tecnico.getId(), adminId);

        assertNotNull(modulo.comentarios().agregarComentario(id, "Sigue fallando", solicitante.getId()));
        assertThrows(SecurityException.class,
                () -> modulo.comentarios().agregarComentario(id, "Intruso", otroSolicitante.getId()));

        modulo.resolucion().iniciarResolucion(id, tecnico.getId());
        modulo.resolucion().cerrarTicket(id, tecnico.getId(), "Se cambio el toner");

        assertThrows(IllegalStateException.class,
                () -> modulo.comentarios().agregarComentario(id, "Otro comentario", solicitante.getId()));
        assertEquals(1, modulo.comentarios().listarComentarios(id, solicitante.getId()).size());
    }

    @Test
    @DisplayName("HU10: el filtro combinado por estado y prioridad devuelve solo los tickets que coinciden")
    void filtroCombinadoEstadoYPrioridad() {
        Long alta = modulo.creacion().crearTicket("Red caida", "Sin red en el piso 2", solicitante.getId()).getId();
        Long baja = modulo.creacion().crearTicket("Mouse", "El mouse falla", solicitante.getId()).getId();
        for (Long id : List.of(alta, baja)) {
            modulo.asignacion().asignarTecnico(id, tecnico.getId(), adminId);
            modulo.resolucion().iniciarResolucion(id, tecnico.getId());
        }
        modulo.clasificacion().definirPrioridad(alta, PrioridadTicket.ALTA, tecnico.getId());
        modulo.clasificacion().definirPrioridad(baja, PrioridadTicket.BAJA, tecnico.getId());

        List<Ticket> resultado = modulo.consulta().filtrar(solicitante.getId(),
                EstadoTicket.EN_RESOLUCION, PrioridadTicket.ALTA, null);

        assertEquals(1, resultado.size());
        assertEquals(alta, resultado.get(0).getId());
        assertTrue(modulo.consulta().filtrar(otroSolicitante.getId(), null, null, null).isEmpty(),
                "Un solicitante no debe ver tickets de otro");
        List<Long> delAdmin = modulo.consulta().filtrar(adminId, null, null, tecnico.getId())
                .stream().map(Ticket::getId).toList();
        assertTrue(delAdmin.containsAll(List.of(alta, baja)),
                "El administrador debe ver los tickets de cualquier solicitante");
    }

    private Usuario crearUsuario(String nombre, String rolNombre) {
        Rol rol = usuarios.findRoleByName(rolNombre);
        assertNotNull(rol, "Falta el rol " + rolNombre + " en la base");
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Usuario usuario = new Usuario(nombre, "it-" + sufijo + "@sigu.cl", "clave-it", true, rol);
        usuarios.save(usuario);
        usuariosCreados.add(usuario.getId());
        return usuario;
    }

    private Long primeraCategoriaId() {
        return modulo.clasificacion().listarCategorias(tecnico.getId()).get(0).getId();
    }

    private String estadoEnBase(Long ticketId) {
        return (String) filaTicket(ticketId)[0];
    }

    private Object[] filaTicket(Long ticketId) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return (Object[]) em.createNativeQuery(
                            "SELECT estado, resolucion, fecha_cierre, prioridad FROM tickets WHERE id = :id")
                    .setParameter("id", ticketId).getSingleResult();
        } finally {
            em.close();
        }
    }

    private long contarTickets() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return ((Number) em.createNativeQuery("SELECT COUNT(*) FROM tickets").getSingleResult()).longValue();
        } finally {
            em.close();
        }
    }
}
