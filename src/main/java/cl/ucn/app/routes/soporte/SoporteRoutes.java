package cl.ucn.app.routes.soporte;

import cl.ucn.app.controller.soporte.SoporteController;
import io.javalin.config.JavalinConfig;

public class SoporteRoutes {
    private SoporteRoutes(){}

    public static void register(JavalinConfig config) {
        SoporteController controller = new SoporteController();
        config.routes.get("/soporte", controller::mostrarInicio);
        config.routes.post("/api/soporte/tickets", controller::crearTicket);
        config.routes.post("/api/soporte/usuarios", controller::registrarUsuario);
        config.routes.get("/api/soporte/tecnicos", controller::listarTecnicos);
        config.routes.get("/api/soporte/tickets/pendientes", controller::listarPendientes);
        config.routes.put("/api/soporte/tickets/{id}/asignacion", controller::asignarTecnico);
        config.routes.get("/api/soporte/tickets/asignados", controller::listarAsignados);
        config.routes.put("/api/soporte/tickets/{id}/resolucion", controller::iniciarResolucion);
        config.routes.get("/api/soporte/tickets/en-resolucion", controller::listarEnResolucion);
        config.routes.put("/api/soporte/tickets/{id}/cierre", controller::cerrarTicket);
        config.routes.get("/api/soporte/categorias", controller::listarCategorias);
        config.routes.put("/api/soporte/tickets/{id}/categoria", controller::clasificarTicket);
        config.routes.put("/api/soporte/tickets/{id}/prioridad", controller::definirPrioridad);
        config.routes.get("/api/soporte/tickets/para-comentarios", controller::listarTicketsParaComentarios);
        config.routes.get("/api/soporte/tickets/{id}/comentarios", controller::listarComentarios);
        config.routes.post("/api/soporte/tickets/{id}/comentarios", controller::agregarComentario);
        config.routes.get("/api/soporte/tickets/{id}/historial", controller::listarHistorial);
        config.routes.get("/api/soporte/tickets", controller::filtrarTickets);
    }
}
