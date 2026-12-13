package cl.ucn.app.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Error de validación de un formulario.
 *
 * <p>Puede referirse a un campo puntual ({@code campo} + {@code mensaje}) o a varios campos a
 * la vez mediante un mapa {@code campo -> mensaje}. Cuando no hay un campo asociado, el mapa
 * de errores queda vacío y el mensaje describe el problema de forma general.</p>
 */
public class ValidationException extends BusinessException {

    private final String campo;
    private final Map<String, String> errores;

    public ValidationException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
        this.errores = campo == null ? Map.of() : Map.of(campo, mensaje);
    }

    public ValidationException(Map<String, String> errores) {
        super(errores.values().iterator().next());
        this.campo = errores.keySet().iterator().next();
        this.errores = Collections.unmodifiableMap(new LinkedHashMap<>(errores));
    }

    public String getCampo() {
        return campo;
    }

    public Map<String, String> getErrores() {
        return errores;
    }
}
