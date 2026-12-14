package cl.ucn.app.service.soporte;

final class ValidacionesSoporte {
    private ValidacionesSoporte() {}

    static void validarId(Long id, String tipo) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(tipo + " no válido.");
        }
    }
}
