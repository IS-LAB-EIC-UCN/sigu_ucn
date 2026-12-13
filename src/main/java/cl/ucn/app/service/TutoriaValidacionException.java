package cl.ucn.app.service;

import cl.ucn.app.exception.ValidationException;

import java.util.Map;

/**
 * Error de validación del módulo de tutorías.
 *
 * <p>Se mantiene por compatibilidad con el código y las pruebas existentes; hereda toda la
 * semántica de {@link ValidationException} y, por lo tanto, es manejada por el handler global
 * como un 400.</p>
 */
public class TutoriaValidacionException extends ValidationException {

    public TutoriaValidacionException(String campo, String mensaje) {
        super(campo, mensaje);
    }

    public TutoriaValidacionException(Map<String, String> errores) {
        super(errores);
    }
}
