package cl.ucn.app.service;

/**
 * Estrategia de cálculo de multas por días de atraso (RN-05).
 * Aplica OCP y LSP: permite incorporar nuevas políticas de cobro sin modificar
 * los servicios que la utilizan, garantizando que cualquier implementación
 * retorne 0 cuando diasAtraso <= 0 y un valor no negativo en caso contrario.
 */
public interface PoliticaMulta {
    long calcularMonto(int diasAtraso);
}
