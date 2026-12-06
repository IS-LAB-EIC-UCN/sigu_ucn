
package cl.ucn.app.routes;

import cl.ucn.app.controller.IngresoEstacionamientoController;
import io.javalin.config.JavalinConfig;

public final class IngresoEstacionamientoRoutes {

    private IngresoEstacionamientoRoutes() {
    }

    public static void register(JavalinConfig config) {
        register(config, new IngresoEstacionamientoController());
    }

    static void register(
            JavalinConfig config,
            IngresoEstacionamientoController controller) {

        config.routes.get(
                "/estacionamientos/ingreso",
                controller::mostrarFormulario);

        config.routes.post(
                "/estacionamientos/ingreso",
                controller::registrarIngreso);

        config.routes.post(
                "/estacionamientos/ingreso/autorizaciones",
                controller::autorizarIngreso);
    }
}
