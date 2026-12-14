package cl.ucn.app.model.soporte;

import cl.ucn.app.model.Rol;
import cl.ucn.app.model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TicketTest {

    private Usuario solicitante;
    private Usuario admin;
    private Usuario tecnico;
    private Usuario otroTecnico;
    private Ticket ticket;

    @BeforeEach
    void setUp() {
        solicitante = usuario("Estudiante Demo", "ESTUDIANTE");
        admin = usuario("Administrador General", "ADMIN");
        tecnico = usuario("Tecnico Demo", "TECNICO");
        otroTecnico = usuario("Otro Tecnico", "TECNICO");
        ticket = new Ticket("No funciona wifi", "Sin conexión en sala A101", solicitante);
    }

    @Test
    void nuevoTicket_quedaCreadoYRegistraHistorial() {
        assertEquals(EstadoTicket.CREADO, ticket.getEstado());
        assertEquals(1, ticket.getHistorial().size());

        HistorialTicket entrada = ticket.getHistorial().get(0);
        assertEquals("Ticket creado", entrada.getAccionRealizada());
        assertNull(entrada.getEstadoAnterior());
        assertEquals(EstadoTicket.CREADO, entrada.getEstadoNuevo());
        assertSame(solicitante, entrada.getAutor());
    }

    @Test
    void asignarTecnico_pasaAAsignadoYRegistraHistorialConAutorAdmin() {
        ticket.asignarTecnico(tecnico, admin);

        assertEquals(EstadoTicket.ASIGNADO, ticket.getEstado());
        HistorialTicket entrada = ultima(ticket.getHistorial());
        assertSame(admin, entrada.getAutor());
        assertEquals(EstadoTicket.CREADO, entrada.getEstadoAnterior());
        assertEquals(EstadoTicket.ASIGNADO, entrada.getEstadoNuevo());
        assertEquals("Técnico asignado: Tecnico Demo", entrada.getAccionRealizada());
    }

    @Test
    void asignarTecnico_mismoTecnicoYaAsignado_lanzaIllegalStateYNoDuplicaHistorial() {
        ticket.asignarTecnico(tecnico, admin);
        int entradas = ticket.getHistorial().size();

        assertThrows(IllegalStateException.class, () -> ticket.asignarTecnico(tecnico, admin));
        assertEquals(entradas, ticket.getHistorial().size());
    }

    @Test
    void iniciarResolucion_porOtroTecnico_lanzaSecurityException() {
        ticket.asignarTecnico(tecnico, admin);

        assertThrows(SecurityException.class, () -> ticket.iniciarResolucion(otroTecnico));
        assertEquals(EstadoTicket.ASIGNADO, ticket.getEstado());
    }

    @Test
    void cerrar_sinResolucion_lanzaIllegalState() {
        dejarEnResolucion();

        assertThrows(IllegalStateException.class, () -> ticket.cerrar(tecnico));
        assertEquals(EstadoTicket.EN_RESOLUCION, ticket.getEstado());
    }

    @Test
    void cerrar_conResolucion_quedaCerradoConFechaEHistorial() {
        dejarEnResolucion();

        ticket.registrarResolucion("Se reinició el router", tecnico);
        ticket.cerrar(tecnico);

        assertEquals(EstadoTicket.CERRADO, ticket.getEstado());
        assertNotNull(ticket.getFechaCierre());
        assertEquals("Se reinició el router", ticket.getResolucion());
        HistorialTicket entrada = ultima(ticket.getHistorial());
        assertEquals("Ticket cerrado", entrada.getAccionRealizada());
        assertEquals(EstadoTicket.EN_RESOLUCION, entrada.getEstadoAnterior());
        assertEquals(EstadoTicket.CERRADO, entrada.getEstadoNuevo());
    }

    @Test
    void ticketCerrado_noAdmiteNuevaAsignacion() {
        dejarEnResolucion();
        ticket.registrarResolucion("Se reinició el router", tecnico);
        ticket.cerrar(tecnico);

        assertThrows(IllegalStateException.class, () -> ticket.asignarTecnico(tecnico, admin));
    }

    @Test
    void cerrar_porOtroTecnico_lanzaSecurityException() {
        dejarEnResolucion();
        ticket.registrarResolucion("Se reinició el router", tecnico);

        assertThrows(SecurityException.class, () -> ticket.cerrar(otroTecnico));
    }

    @Test
    void clasificar_porTecnicoAsignado_registraCategoriaEHistorialSinCambiarEstado() {
        ticket.asignarTecnico(tecnico, admin);
        Categoria categoria = new Categoria("Conectividad", "Red");
        ticket.clasificar(categoria, tecnico);

        assertSame(categoria, ticket.getCategoria());
        assertEquals(EstadoTicket.ASIGNADO, ticket.getEstado());
        HistorialTicket entrada = ultima(ticket.getHistorial());
        assertSame(tecnico, entrada.getAutor());
        assertNotNull(entrada.getFechaCambio());
        assertEquals("Categoría asignada: Conectividad", entrada.getAccionRealizada());
        assertNull(entrada.getEstadoAnterior());
        assertNull(entrada.getEstadoNuevo());
    }

    @Test
    void clasificar_enResolucion_permitePrimeraClasificacion() {
        dejarEnResolucion();
        Categoria categoria = new Categoria("Software", "Aplicaciones");
        ticket.clasificar(categoria, tecnico);

        assertSame(categoria, ticket.getCategoria());
        assertEquals(EstadoTicket.EN_RESOLUCION, ticket.getEstado());
        assertEquals("Categoría asignada: Software", ultima(ticket.getHistorial()).getAccionRealizada());
    }

    @Test
    void clasificar_ticketYaClasificado_rechazaOperacion() {
        ticket.asignarTecnico(tecnico, admin);
        Categoria original = new Categoria("Hardware", "Equipos físicos");
        Categoria nueva = new Categoria("Software", "Aplicaciones");
        ticket.clasificar(original, tecnico);
        int historialAnterior = ticket.getHistorial().size();

        IllegalStateException excepcion = assertThrows(IllegalStateException.class,
                () -> ticket.clasificar(nueva, tecnico));

        assertEquals("El ticket ya tiene una categoría asignada.", excepcion.getMessage());
        assertSame(original, ticket.getCategoria());
        assertEquals(historialAnterior, ticket.getHistorial().size());
        assertEquals(EstadoTicket.ASIGNADO, ticket.getEstado());
    }

    @Test
    void clasificar_conMismaCategoria_rechazaOperacionSinDuplicarHistorial() {
        dejarEnResolucion();
        Categoria categoria = new Categoria("Hardware", null);
        ticket.clasificar(categoria, tecnico);
        int historialAnterior = ticket.getHistorial().size();

        assertThrows(IllegalStateException.class, () -> ticket.clasificar(categoria, tecnico));

        assertSame(categoria, ticket.getCategoria());
        assertEquals(historialAnterior, ticket.getHistorial().size());
        assertEquals(EstadoTicket.EN_RESOLUCION, ticket.getEstado());
    }

    @Test
    void clasificar_sinTecnicoAsignado_rechazaOperacion() {
        assertThrows(SecurityException.class,
                () -> ticket.clasificar(new Categoria("Hardware", null), tecnico));
        assertNull(ticket.getCategoria());
    }

    @Test
    void clasificar_porOtroTecnico_noModificaTicket() {
        ticket.asignarTecnico(tecnico, admin);
        int historialAnterior = ticket.getHistorial().size();
        assertThrows(SecurityException.class,
                () -> ticket.clasificar(new Categoria("Hardware", null), otroTecnico));
        assertNull(ticket.getCategoria());
        assertEquals(historialAnterior, ticket.getHistorial().size());
    }

    @Test
    void clasificar_ticketCerrado_noModificaTicket() {
        dejarEnResolucion();
        Categoria original = new Categoria("Hardware", null);
        ticket.clasificar(original, tecnico);
        ticket.registrarResolucion("Resuelto", tecnico);
        ticket.cerrar(tecnico);
        int historialAnterior = ticket.getHistorial().size();
        assertThrows(IllegalStateException.class,
                () -> ticket.clasificar(new Categoria("Software", null), tecnico));
        assertSame(original, ticket.getCategoria());
        assertEquals(historialAnterior, ticket.getHistorial().size());
    }

    @Test
    void clasificar_sinCategoria_rechazaOperacion() {
        ticket.asignarTecnico(tecnico, admin);
        assertThrows(IllegalArgumentException.class, () -> ticket.clasificar(null, tecnico));
        assertNull(ticket.getCategoria());
    }

    @Test
    void nuevoTicket_noTienePrioridad() {
        assertNull(ticket.getPrioridad());
    }

    @Test
    void definirPrioridad_porTecnicoAsignado_registraHistorialSinCambiarEstado() {
        ticket.asignarTecnico(tecnico, admin);
        int historialAnterior = ticket.getHistorial().size();
        ticket.definirPrioridad(PrioridadTicket.ALTA, tecnico);

        assertEquals(PrioridadTicket.ALTA, ticket.getPrioridad());
        assertEquals(EstadoTicket.ASIGNADO, ticket.getEstado());
        assertNull(ticket.getCategoria());
        assertEquals(historialAnterior + 1, ticket.getHistorial().size());
        HistorialTicket entrada = ultima(ticket.getHistorial());
        assertSame(tecnico, entrada.getAutor());
        assertNotNull(entrada.getFechaCambio());
        assertEquals("Prioridad: Sin definir -> ALTA", entrada.getAccionRealizada());
        assertNull(entrada.getEstadoAnterior());
        assertNull(entrada.getEstadoNuevo());
    }

    @Test
    void definirPrioridad_enResolucion_permiteModificarSinCambiarCategoria() {
        dejarEnResolucion();
        Categoria categoria = new Categoria("Hardware", null);
        ticket.clasificar(categoria, tecnico);
        ticket.definirPrioridad(PrioridadTicket.BAJA, tecnico);
        int historialAnterior = ticket.getHistorial().size();
        ticket.definirPrioridad(PrioridadTicket.URGENTE, tecnico);

        assertEquals(PrioridadTicket.URGENTE, ticket.getPrioridad());
        assertEquals(EstadoTicket.EN_RESOLUCION, ticket.getEstado());
        assertSame(categoria, ticket.getCategoria());
        assertEquals(historialAnterior + 1, ticket.getHistorial().size());
        assertEquals("Prioridad: BAJA -> URGENTE", ultima(ticket.getHistorial()).getAccionRealizada());
    }

    @Test
    void definirPrioridad_mismoValor_noDuplicaHistorial() {
        ticket.asignarTecnico(tecnico, admin);
        ticket.definirPrioridad(PrioridadTicket.MEDIA, tecnico);
        int historialAnterior = ticket.getHistorial().size();

        ticket.definirPrioridad(PrioridadTicket.MEDIA, tecnico);

        assertEquals(PrioridadTicket.MEDIA, ticket.getPrioridad());
        assertEquals(historialAnterior, ticket.getHistorial().size());
    }

    @Test
    void definirPrioridad_sinTecnicoAsignado_rechazaOperacion() {
        assertThrows(SecurityException.class,
                () -> ticket.definirPrioridad(PrioridadTicket.ALTA, tecnico));
        assertNull(ticket.getPrioridad());
        assertEquals(1, ticket.getHistorial().size());
    }

    @Test
    void definirPrioridad_porOtroTecnicoOAdminOsolicitante_rechazaOperacion() {
        ticket.asignarTecnico(tecnico, admin);
        ticket.definirPrioridad(PrioridadTicket.MEDIA, tecnico);
        int historialAnterior = ticket.getHistorial().size();
        for (Usuario actor : List.of(otroTecnico, admin, solicitante)) {
            assertThrows(SecurityException.class,
                    () -> ticket.definirPrioridad(PrioridadTicket.URGENTE, actor));
        }
        assertEquals(PrioridadTicket.MEDIA, ticket.getPrioridad());
        assertEquals(historialAnterior, ticket.getHistorial().size());
    }

    @Test
    void definirPrioridad_ticketCerrado_rechazaInclusoMismoValor() {
        dejarEnResolucion();
        ticket.definirPrioridad(PrioridadTicket.ALTA, tecnico);
        ticket.registrarResolucion("Resuelto", tecnico);
        ticket.cerrar(tecnico);
        int historialAnterior = ticket.getHistorial().size();

        assertThrows(IllegalStateException.class,
                () -> ticket.definirPrioridad(PrioridadTicket.URGENTE, tecnico));
        assertThrows(IllegalStateException.class,
                () -> ticket.definirPrioridad(PrioridadTicket.ALTA, tecnico));
        assertEquals(PrioridadTicket.ALTA, ticket.getPrioridad());
        assertEquals(EstadoTicket.CERRADO, ticket.getEstado());
        assertEquals(historialAnterior, ticket.getHistorial().size());
    }

    @Test
    void definirPrioridad_valorNulo_rechazaOperacion() {
        ticket.asignarTecnico(tecnico, admin);
        int historialAnterior = ticket.getHistorial().size();
        assertThrows(IllegalArgumentException.class, () -> ticket.definirPrioridad(null, tecnico));
        assertNull(ticket.getPrioridad());
        assertEquals(historialAnterior, ticket.getHistorial().size());
    }

    private void dejarEnResolucion() {
        ticket.asignarTecnico(tecnico, admin);
        ticket.iniciarResolucion(tecnico);
    }

    private static Usuario usuario(String nombre, String rol) {
        return new Usuario(nombre, nombre.replace(' ', '.') + "@sigu.cl", "clave", true, new Rol(rol));
    }

    private static HistorialTicket ultima(List<HistorialTicket> historial) {
        return historial.get(historial.size() - 1);
    }
    @Test
    void agregarComentario_solicitanteEnTicketCreado_registraAutorFechaEHistorial() {
        Comentario comentario = ticket.agregarComentario("  Más información  ", solicitante);
        assertSame(ticket, comentario.getTicket());
        assertSame(solicitante, comentario.getAutor());
        assertEquals("Más información", comentario.getContenido());
        assertNotNull(comentario.getFecha());
        assertEquals(EstadoTicket.CREADO, ticket.getEstado());
        assertEquals(2, ticket.getHistorial().size());
        HistorialTicket entrada = ultima(ticket.getHistorial());
        assertSame(solicitante, entrada.getAutor());
        assertEquals("Comentario agregado", entrada.getAccionRealizada());
        assertNull(entrada.getEstadoAnterior());
        assertNull(entrada.getEstadoNuevo());
    }

    @Test
    void agregarComentario_tecnicoAsignado_permiteVariosSinCambiarDatos() {
        dejarEnResolucion();
        Categoria categoria = new Categoria("Hardware", null);
        ticket.clasificar(categoria, tecnico);
        ticket.definirPrioridad(PrioridadTicket.ALTA, tecnico);
        int antes = ticket.getHistorial().size();
        Comentario primero = ticket.agregarComentario("Revisando equipo", tecnico);
        Comentario segundo = ticket.agregarComentario("Prueba completada", tecnico);
        assertSame(tecnico, primero.getAutor());
        assertEquals("Prueba completada", segundo.getContenido());
        assertEquals(antes + 2, ticket.getHistorial().size());
        assertEquals(EstadoTicket.EN_RESOLUCION, ticket.getEstado());
        assertSame(categoria, ticket.getCategoria());
        assertEquals(PrioridadTicket.ALTA, ticket.getPrioridad());
    }

    @Test
    void agregarComentario_solicitanteAjenoOtroTecnicoYAdmin_rechazaSinHistorial() {
        ticket.asignarTecnico(tecnico, admin);
        Usuario ajeno = usuario("Otro estudiante", "ESTUDIANTE");
        int antes = ticket.getHistorial().size();
        for (Usuario actor : List.of(ajeno, otroTecnico, admin)) {
            assertThrows(SecurityException.class, () -> ticket.agregarComentario("Texto", actor));
            assertThrows(SecurityException.class, () -> ticket.validarAccesoComentarios(actor));
        }
        assertEquals(antes, ticket.getHistorial().size());
    }

    @Test
    void agregarComentario_tecnicoPropietario_actuaComoSolicitante() {
        Ticket propio = new Ticket("Problema", "Descripción", otroTecnico);
        assertSame(otroTecnico, propio.agregarComentario("Detalle", otroTecnico).getAutor());
    }

    @Test
    void agregarComentario_ticketCerrado_permiteLeerPeroNoEscribir() {
        dejarEnResolucion();
        ticket.registrarResolucion("Solucionado", tecnico);
        ticket.cerrar(tecnico);
        ticket.validarAccesoComentarios(solicitante);
        ticket.validarAccesoComentarios(tecnico);
        int antes = ticket.getHistorial().size();
        assertThrows(IllegalStateException.class, () -> ticket.agregarComentario("Texto", solicitante));
        assertThrows(IllegalStateException.class, () -> ticket.agregarComentario("Texto", tecnico));
        assertEquals(antes, ticket.getHistorial().size());
    }

    @Test
    void agregarComentario_contenidoInvalido_noRegistraHistorial() {
        int antes = ticket.getHistorial().size();
        for (String texto : new String[]{null, "", " \t\n", "a".repeat(2001)}) {
            assertThrows(IllegalArgumentException.class, () -> ticket.agregarComentario(texto, solicitante));
        }
        assertEquals(antes, ticket.getHistorial().size());
        assertEquals(2000, ticket.agregarComentario("a".repeat(2000), solicitante).getContenido().length());
    }

    @Test
    void agregarComentario_usuarioInactivo_rechazaInclusoSiEsPropietario() {
        solicitante.setActivo(false);
        assertThrows(SecurityException.class, () -> ticket.agregarComentario("Texto", solicitante));
        assertThrows(SecurityException.class, () -> ticket.validarAccesoComentarios(solicitante));
        assertEquals(1, ticket.getHistorial().size());
    }
}