package cl.ucn.app.service;

// El cajero solo entrega pedidos que el barista ya marcó como LISTO.
public class TransicionCajero implements ReglaTransicionEstado {

    @Override
    public String siguienteEstadoPermitido(String estadoActual) {
        if ("LISTO".equals(estadoActual)) {
            return "ENTREGADO";
        }
        return null;
    }
}
