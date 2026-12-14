package cl.ucn.app.service;

import java.math.BigDecimal;

final class Monto {

    // precio, precio_registrado y total se guardan como NUMERIC(10, 2).
    private static final BigDecimal MAXIMO = new BigDecimal("99999999.99");

    private Monto() {
    }

    static void validar(BigDecimal valor, String campo) {
        if (valor == null || valor.signum() < 0) {
            throw new IllegalArgumentException(campo + " debe ser igual o superior a cero.");
        }
        if (valor.compareTo(MAXIMO) > 0) {
            throw new IllegalArgumentException(campo + " no puede superar $99.999.999,99.");
        }
        if (valor.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException(campo + " admite hasta dos decimales.");
        }
    }
}
