package cl.ucn.app.model.soporte;

public record HistorialDetalle(String fecha, String autor, String accion,
                               String estadoAnterior, String estadoNuevo) {}
