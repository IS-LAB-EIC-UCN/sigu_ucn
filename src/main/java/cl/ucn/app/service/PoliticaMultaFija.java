package cl.ucn.app.service;

/**
 * Implementación estándar de {@link PoliticaMulta}: tarifa fija por día corrido de atraso.
 * Según la definición del dominio (Entregable 1, RN-05), la tarifa por defecto es $500/día.
 */
public class PoliticaMultaFija implements PoliticaMulta {

    public static final long MONTO_DIARIO_DEFECTO = 500L;

    private final long montoPorDia;

    public PoliticaMultaFija() {
        this(MONTO_DIARIO_DEFECTO);
    }

    public PoliticaMultaFija(long montoPorDia) {
        if (montoPorDia < 0) {
            throw new IllegalArgumentException("El monto diario de multa no puede ser negativo.");
        }
        this.montoPorDia = montoPorDia;
    }

    @Override
    public long calcularMonto(int diasAtraso) {
        if (diasAtraso <= 0) {
            return 0L;
        }
        return diasAtraso * montoPorDia;
    }

    public long getMontoPorDia() {
        return montoPorDia;
    }
}
