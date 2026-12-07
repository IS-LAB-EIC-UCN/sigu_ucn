package cl.ucn.app.controller;

import cl.ucn.app.service.ReservaEstacionamientoService.EstacionamientoDisponible;

import java.util.List;

final class DisponibilidadJson {
    private DisponibilidadJson() {
    }

    static String estacionamientos(List<EstacionamientoDisponible> espacios) {
        var json = new StringBuilder("{\"estacionamientos\":[");
        boolean primero = true;
        for (var espacio : espacios) {
            if (!primero) {
                json.append(',');
            }
            primero = false;
            json.append("{\"id\":\"").append(espacio.id()).append("\",\"codigo\":");
            escribirCadena(json, espacio.codigo());
            json.append(",\"tipo\":");
            escribirCadena(json, espacio.tipo().name());
            json.append('}');
        }
        return json.append("]}").toString();
    }

    static String error(String codigo, String mensaje) {
        var json = new StringBuilder("{\"codigo\":");
        escribirCadena(json, codigo);
        json.append(",\"mensaje\":");
        escribirCadena(json, mensaje);
        return json.append('}').toString();
    }

    private static void escribirCadena(StringBuilder json, String valor) {
        json.append('"');
        for (int i = 0; i < valor.length(); i++) {
            char caracter = valor.charAt(i);
            if (caracter == '"' || caracter == '\\') {
                json.append('\\').append(caracter);
            } else if (caracter < ' ') {
                json.append("\\u00")
                        .append(Character.forDigit(caracter >>> 4, 16))
                        .append(Character.forDigit(caracter & 0xf, 16));
            } else {
                json.append(caracter);
            }
        }
        json.append('"');
    }
}
