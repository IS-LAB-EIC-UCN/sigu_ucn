package cl.ucn.app.service;

// El barista solo atiende la preparación: PENDIENTE -> EN_PREPARACION -> LISTO.
public class TransicionBarista implements ReglaTransicionEstado {

    @Override
    public String siguienteEstadoPermitido(String estadoActual) {
        if ("PENDIENTE".equals(estadoActual)) {
            return "EN_PREPARACION";
        }
        if ("EN_PREPARACION".equals(estadoActual)) {
            return "LISTO";
        }
        return null;
    }
}
