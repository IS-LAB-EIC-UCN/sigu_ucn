
package cl.ucn.app.routes;

import cl.ucn.app.controller.AdminEstacionamientoController;
import cl.ucn.app.controller.EstacionamientoController;
import cl.ucn.app.controller.HistorialEstacionamientoController;
import cl.ucn.app.controller.ReservaEstacionamientoController;
import io.javalin.config.JavalinConfig;

public final class EstacionamientoRoutes {

    private EstacionamientoRoutes() {
    }

    public static void register(JavalinConfig config) {
        register(config,
                new AdminEstacionamientoController(),
                new ReservaEstacionamientoController(),
                new EstacionamientoController());

        IngresoEstacionamientoRoutes.register(config);
        SalidaEstacionamientoRoutes.register(config);

        HistorialEstacionamientoController historialController =
            new HistorialEstacionamientoController();

        config.routes.get(
                "/estacionamientos/historial",
                historialController::mostrar
        );
    }

    static void register(JavalinConfig config, AdminEstacionamientoController adminController,
            ReservaEstacionamientoController reservas) {
        register(config, adminController, reservas, new EstacionamientoController());
    }

    static void register(JavalinConfig config, AdminEstacionamientoController adminController,
            ReservaEstacionamientoController reservas, EstacionamientoController controller) {
        config.routes.get("/estacionamientos/disponibilidad", controller::consultarDisponibilidad);
        config.routes.post(
                "/estacionamientos/reservar",
                controller::registrarReserva
        );

        config.routes.get("/estacionamientos/admin", adminController::mostrarCatalogo);
        config.routes.post("/estacionamientos/admin", adminController::registrar);
        config.routes.post("/estacionamientos/admin/{id}/habilitacion", adminController::cambiarHabilitacion);
        config.routes.get("/estacionamientos/admin/reservas", reservas::mostrarAdministracion);
        config.routes.post("/estacionamientos/admin/reservas/{id}/cancelar", reservas::cancelarComoAdministrador);
        config.routes.post("/estacionamientos/reservas/{id}/cancelar", reservas::cancelarPropia);
    }
}
