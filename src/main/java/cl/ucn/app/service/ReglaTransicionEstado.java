package cl.ucn.app.service;

// Contrato para definir qué transición de estado puede realizar cada rol (SOLID: SRP, OCP y LSP).
public interface ReglaTransicionEstado {

    String siguienteEstadoPermitido(String estadoActual);

    default boolean puedeAvanzar(String estadoActual) {
        return siguienteEstadoPermitido(estadoActual) != null;
    }
}
