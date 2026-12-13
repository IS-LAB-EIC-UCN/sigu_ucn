package cl.ucn.app.exception;

/**
 * Recurso inexistente o no visible para el usuario. Se traduce a HTTP 404.
 */
public class NotFoundException extends BusinessException {

    public NotFoundException(String mensaje) {
        super(mensaje);
    }
}
