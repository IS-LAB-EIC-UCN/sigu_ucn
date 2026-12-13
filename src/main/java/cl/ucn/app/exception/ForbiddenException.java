package cl.ucn.app.exception;

/**
 * El usuario está autenticado pero no tiene permisos para la operación. Se traduce a HTTP 403.
 */
public class ForbiddenException extends BusinessException {

    public ForbiddenException(String mensaje) {
        super(mensaje);
    }
}
