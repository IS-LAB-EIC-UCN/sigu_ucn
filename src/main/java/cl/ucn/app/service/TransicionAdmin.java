package cl.ucn.app.service;

// El administrador puede avanzar cualquier paso válido del flujo de preparación y entrega.
public class TransicionAdmin implements ReglaTransicionEstado {

    @Override
    public String siguienteEstadoPermitido(String estadoActual) {
        if ("PENDIENTE".equals(estadoActual)) {
            return "EN_PREPARACION";
        }
        if ("EN_PREPARACION".equals(estadoActual)) {
            return "LISTO";
        }
        if ("LISTO".equals(estadoActual)) {
            return "ENTREGADO";
        }
        return null;
    }
}
