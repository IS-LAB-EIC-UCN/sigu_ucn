package cl.ucn.app.service;

import cl.ucn.app.exception.ValidationException;

import java.util.Map;

public class TutoriaValidacionException extends ValidationException {

    public TutoriaValidacionException(String campo, String mensaje) {
        super(campo, mensaje);
    }

    public TutoriaValidacionException(Map<String, String> errores) {
        super(errores);
    }
}
