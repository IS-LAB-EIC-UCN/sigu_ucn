package cl.ucn.app.controller;

import cl.ucn.app.service.AccesoDenegadoException;
import cl.ucn.app.service.DatosInvalidosException;
import io.javalin.http.Context;

/**
 * Utilidad compartida de control de acceso y parseo HTTP para los controladores
 * del módulo Biblioteca (RNF-01, RNF-02, SRP).
 */
final class BibliotecaAuthHelper {

    private BibliotecaAuthHelper() {
    }

    static boolean tieneSesion(Context ctx) {
        return ctx.sessionAttribute("usuarioNombre") != null;
    }

    static boolean esBibliotecario(Context ctx) {
        String rol = ctx.sessionAttribute("usuarioRol");
        return "ADMIN".equalsIgnoreCase(rol);
    }

    static boolean aceptaHtml(Context ctx) {
        String accept = ctx.header("Accept");
        return accept != null && accept.contains("text/html");
    }

    static void exigirSesion(Context ctx) {
        if (!tieneSesion(ctx)) {
            throw new AccesoDenegadoException(401, "Debe iniciar sesión para acceder al módulo de Biblioteca.");
        }
    }

    static void exigirRolBibliotecario(Context ctx) {
        exigirSesion(ctx);
        if (!esBibliotecario(ctx)) {
            throw new AccesoDenegadoException(403, "Acceso denegado: operación exclusiva para Bibliotecario.");
        }
    }

    static boolean redirigirSiNoAutenticado(Context ctx) {
        if (tieneSesion(ctx)) {
            return false;
        }
        if (aceptaHtml(ctx)) {
            ctx.redirect("/login");
            return true;
        }
        throw new AccesoDenegadoException(401, "Debe iniciar sesión para acceder al módulo de Biblioteca.");
    }

    static Long parsearLongObligatorio(String valor, String nombreCampo) {
        if (valor == null || valor.isBlank()) {
            throw new DatosInvalidosException(nombreCampo, "El campo " + nombreCampo + " es obligatorio.");
        }
        try {
            return Long.parseLong(valor.trim());
        } catch (NumberFormatException e) {
            throw new DatosInvalidosException(nombreCampo, "El campo " + nombreCampo + " debe ser numérico.");
        }
    }

    /**
     * Parsea directamente como int: un valor fuera del rango de int se rechaza
     * en vez de desbordar silenciosamente (p. ej. 4294969296 no se convierte en 2000).
     */
    static int parsearIntObligatorio(String valor, String nombreCampo) {
        if (valor == null || valor.isBlank()) {
            throw new DatosInvalidosException(nombreCampo, "El campo " + nombreCampo + " es obligatorio.");
        }
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException e) {
            throw new DatosInvalidosException(nombreCampo, "El campo " + nombreCampo + " debe ser un número entero válido.");
        }
    }
}
