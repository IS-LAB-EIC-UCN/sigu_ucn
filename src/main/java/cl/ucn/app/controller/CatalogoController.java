package cl.ucn.app.controller;

import cl.ucn.app.service.CatalogoService;
import cl.ucn.app.service.DatosInvalidosException;
import io.javalin.http.Context;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Controlador dedicado a la administración del catálogo bibliográfico (CU-06, CU-07 / RF-02, RF-10).
 * Depende únicamente de {@link CatalogoService} (SRP, ISP, DIP).
 */
public class CatalogoController {

    private static final Map<String, String> MENSAJES_EXITO = Map.of(
            "libro", "Libro y ejemplares incorporados al catálogo.",
            "libroEditado", "Datos del libro actualizados correctamente.",
            "ejemplar", "Nuevo ejemplar agregado al catálogo.",
            "ejemplarEstado", "Estado del ejemplar actualizado correctamente.",
            "autor", "Autor registrado correctamente.",
            "autorEditado", "Autor actualizado correctamente.",
            "categoria", "Categoría registrada correctamente.",
            "categoriaEditada", "Categoría actualizada correctamente."
    );

    private final CatalogoService catalogoService;

    public CatalogoController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
    }

    public void showCatalogoAdmin(Context ctx) {
        if (BibliotecaAuthHelper.redirigirSiNoAutenticado(ctx)) return;
        BibliotecaAuthHelper.exigirRolBibliotecario(ctx);

        String q = ctx.queryParam("q");
        Map<String, Object> model = new HashMap<>();
        model.put("title", "Administrar Catálogo - SIGU-UCN");
        model.put("usuarioNombre", ctx.sessionAttribute("usuarioNombre"));
        model.put("usuarioRol", ctx.sessionAttribute("usuarioRol"));
        model.put("esBibliotecario", true);
        model.put("libros", catalogoService.buscarLibros(q));
        model.put("categorias", catalogoService.listarCategorias());
        model.put("autores", catalogoService.listarAutores());
        model.put("busqueda", q != null ? q : "");
        String clave = ctx.queryParam("success");
        model.put("mensajeExito", clave == null ? null : MENSAJES_EXITO.get(clave));

        ctx.render("biblioteca/catalogo.jte", model);
    }

    public void registrarLibro(Context ctx) {
        BibliotecaAuthHelper.exigirRolBibliotecario(ctx);

        String isbn = ctx.formParam("isbn");
        String titulo = ctx.formParam("titulo");
        String editorial = ctx.formParam("editorial");
        int anio = BibliotecaAuthHelper.parsearLongObligatorio(ctx.formParam("anio"), "anio").intValue();
        Long categoriaId = BibliotecaAuthHelper.parsearLongObligatorio(ctx.formParam("categoriaId"), "categoriaId");
        List<Long> autoresIds = parsearAutoresIds(ctx);
        int cantidad = BibliotecaAuthHelper.parsearLongObligatorio(ctx.formParam("cantidad"), "cantidad").intValue();
        String ubicacion = ctx.formParam("ubicacion");

        catalogoService.registrarLibroConEjemplares(
                isbn, titulo, editorial, anio, categoriaId, autoresIds, cantidad, ubicacion);
        ctx.redirect("/biblioteca?success=libro");
    }

    public void editarLibro(Context ctx) {
        BibliotecaAuthHelper.exigirRolBibliotecario(ctx);

        Long libroId = BibliotecaAuthHelper.parsearLongObligatorio(ctx.pathParam("id"), "libroId");
        String titulo = ctx.formParam("titulo");
        String editorial = ctx.formParam("editorial");
        int anio = BibliotecaAuthHelper.parsearLongObligatorio(ctx.formParam("anio"), "anio").intValue();
        Long categoriaId = BibliotecaAuthHelper.parsearLongObligatorio(ctx.formParam("categoriaId"), "categoriaId");
        List<Long> autoresIds = parsearAutoresIds(ctx);

        catalogoService.editarLibro(libroId, titulo, editorial, anio, categoriaId, autoresIds);
        ctx.redirect("/biblioteca/catalogo?success=libroEditado");
    }

    public void agregarEjemplar(Context ctx) {
        BibliotecaAuthHelper.exigirRolBibliotecario(ctx);

        Long libroId = BibliotecaAuthHelper.parsearLongObligatorio(ctx.pathParam("id"), "libroId");
        String codigoInventario = ctx.formParam("codigoInventario");
        String ubicacion = ctx.formParam("ubicacion");

        catalogoService.agregarEjemplar(libroId, codigoInventario, ubicacion);
        ctx.redirect("/biblioteca/catalogo?success=ejemplar");
    }

    public void cambiarEstadoEjemplar(Context ctx) {
        BibliotecaAuthHelper.exigirRolBibliotecario(ctx);

        Long ejemplarId = BibliotecaAuthHelper.parsearLongObligatorio(ctx.pathParam("id"), "ejemplarId");
        String accion = ctx.formParam("accion");
        if (accion == null || accion.isBlank()) {
            throw new DatosInvalidosException("accion", "Debe indicar la acción sobre el ejemplar.");
        }
        ejecutarTransicionEjemplar(ejemplarId, accion.trim().toUpperCase());
        ctx.redirect("/biblioteca/catalogo?success=ejemplarEstado");
    }

    public void registrarAutor(Context ctx) {
        BibliotecaAuthHelper.exigirRolBibliotecario(ctx);
        catalogoService.registrarAutor(ctx.formParam("nombre"));
        ctx.redirect("/biblioteca/catalogo?success=autor");
    }

    public void editarAutor(Context ctx) {
        BibliotecaAuthHelper.exigirRolBibliotecario(ctx);
        Long autorId = BibliotecaAuthHelper.parsearLongObligatorio(ctx.pathParam("id"), "autorId");
        catalogoService.editarAutor(autorId, ctx.formParam("nombre"));
        ctx.redirect("/biblioteca/catalogo?success=autorEditado");
    }

    public void registrarCategoria(Context ctx) {
        BibliotecaAuthHelper.exigirRolBibliotecario(ctx);
        catalogoService.registrarCategoria(ctx.formParam("nombre"));
        ctx.redirect("/biblioteca/catalogo?success=categoria");
    }

    public void editarCategoria(Context ctx) {
        BibliotecaAuthHelper.exigirRolBibliotecario(ctx);
        Long categoriaId = BibliotecaAuthHelper.parsearLongObligatorio(ctx.pathParam("id"), "categoriaId");
        catalogoService.editarCategoria(categoriaId, ctx.formParam("nombre"));
        ctx.redirect("/biblioteca/catalogo?success=categoriaEditada");
    }

    private void ejecutarTransicionEjemplar(Long ejemplarId, String accion) {
        switch (accion) {
            case "REPARACION" -> catalogoService.enviarEjemplarAReparacion(ejemplarId);
            case "DISPONIBLE" -> catalogoService.reintegrarEjemplarDisponible(ejemplarId);
            case "BAJA" -> catalogoService.darDeBajaEjemplar(ejemplarId);
            default -> throw new DatosInvalidosException("accion", "Acción de ejemplar no reconocida: " + accion);
        }
    }

    private List<Long> parsearAutoresIds(Context ctx) {
        List<String> raw = ctx.formParams("autorId");
        List<Long> ids = new ArrayList<>();
        for (String valor : raw) {
            if (valor != null && !valor.isBlank()) {
                ids.add(BibliotecaAuthHelper.parsearLongObligatorio(valor, "autorId"));
            }
        }
        return ids;
    }
}
