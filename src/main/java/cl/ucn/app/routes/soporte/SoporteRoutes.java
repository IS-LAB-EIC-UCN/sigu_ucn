package cl.ucn.app.routes.soporte;

import cl.ucn.app.controller.soporte.*;
import io.javalin.config.JavalinConfig;

public class SoporteRoutes {
    private SoporteRoutes() {}

    public static void register(JavalinConfig config) {
        ModuloSoporte modulo = ModuloSoporte.conJpa();
        PaginaSoporteController pagina = modulo.paginaController();
        TicketController tickets = modulo.ticketController();
        AsignacionController asignacion = modulo.asignacionController();
        ResolucionController resolucion = modulo.resolucionController();
        ClasificacionController clasificacion = modulo.clasificacionController();
        ComentarioController comentarios = modulo.comentarioController();
        UsuarioController usuarios = modulo.usuarioController();

        config.routes.get("/soporte", pagina::mostrarInicio);
        config.routes.post("/api/soporte/tickets", tickets::crearTicket);
        config.routes.get("/api/soporte/tickets", tickets::filtrarTickets);
        config.routes.post("/api/soporte/usuarios", usuarios::registrarUsuario);
        config.routes.get("/api/soporte/tecnicos", asignacion::listarTecnicos);
        config.routes.get("/api/soporte/tickets/pendientes", asignacion::listarPendientes);
        config.routes.put("/api/soporte/tickets/{id}/asignacion", asignacion::asignarTecnico);
        config.routes.get("/api/soporte/tickets/asignados", resolucion::listarAsignados);
        config.routes.put("/api/soporte/tickets/{id}/resolucion", resolucion::iniciarResolucion);
        config.routes.get("/api/soporte/tickets/en-resolucion", resolucion::listarEnResolucion);
        config.routes.put("/api/soporte/tickets/{id}/cierre", resolucion::cerrarTicket);
        config.routes.get("/api/soporte/categorias", clasificacion::listarCategorias);
        config.routes.put("/api/soporte/tickets/{id}/categoria", clasificacion::clasificarTicket);
        config.routes.put("/api/soporte/tickets/{id}/prioridad", clasificacion::definirPrioridad);
        config.routes.get("/api/soporte/tickets/para-comentarios", comentarios::listarTicketsParaComentarios);
        config.routes.get("/api/soporte/tickets/{id}/comentarios", comentarios::listarComentarios);
        config.routes.post("/api/soporte/tickets/{id}/comentarios", comentarios::agregarComentario);
        config.routes.get("/api/soporte/tickets/{id}/historial", comentarios::listarHistorial);
    }
}
