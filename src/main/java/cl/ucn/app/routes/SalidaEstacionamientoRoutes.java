package cl.ucn.app.routes;

import cl.ucn.app.controller.SalidaEstacionamientoController;
import io.javalin.config.JavalinConfig;

/**
 * HU-07-05: rutas de salida de estacionamiento.
 */
public final class SalidaEstacionamientoRoutes {

    private SalidaEstacionamientoRoutes() {
    }

    public static void register(JavalinConfig config) {
        register(config, new SalidaEstacionamientoController());
    }

    static void register(
            JavalinConfig config,
            SalidaEstacionamientoController controller) {

        config.routes.get(
                "/estacionamientos/salida",
                controller::mostrarFormulario);
        config.routes.post(
                "/estacionamientos/salida",
                controller::registrarSalida);
    }
}
