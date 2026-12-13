package cl.ucn.app.exception;

/**
 * Error de negocio controlado.
 *
 * <p>El mensaje de estas excepciones está pensado para mostrarse al usuario final: no debe
 * contener detalles técnicos ni trazas. El manejador global ({@code ErrorHandlers}) las
 * traduce a una respuesta HTTP 4xx con la vista de error del módulo.</p>
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String mensaje) {
        super(mensaje);
    }

    public BusinessException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
