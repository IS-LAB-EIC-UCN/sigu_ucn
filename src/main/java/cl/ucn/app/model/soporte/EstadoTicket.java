package cl.ucn.app.model.soporte;

public enum EstadoTicket {
    CREADO(true, false),
    ASIGNADO(true, false),
    EN_RESOLUCION(false, false),
    CERRADO(false, true);

    private final boolean admiteAsignacion;
    private final boolean esFinal;

    EstadoTicket(boolean admiteAsignacion, boolean esFinal) {
        this.admiteAsignacion = admiteAsignacion;
        this.esFinal = esFinal;
    }

    public boolean admiteAsignacion() {
        return admiteAsignacion;
    }

    public boolean esFinal() {
        return esFinal;
    }
}
