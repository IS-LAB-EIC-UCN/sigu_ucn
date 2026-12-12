package cl.ucn.app.controller;

import cl.ucn.app.dto.NuevoProveedorDTO;
import cl.ucn.app.exception.ReglaNegocioException;
import cl.ucn.app.service.ProveedorService;
import io.javalin.http.Context;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** CU06: formulario, registro y listado de proveedores del laboratorio. */
public class ProveedorController extends InventarioControllerBase {
    private final ProveedorService proveedores;

    public ProveedorController(ProveedorService proveedores) {
        this.proveedores = proveedores;
    }

    public void lista(Context ctx) {
        render(ctx, "proveedores.jte", "Proveedores", Map.of("proveedores", proveedores.listar()));
    }

    public void formulario(Context ctx) {
        mostrarFormulario(ctx, Map.of(), null);
    }

    public void registrar(Context ctx) {
        Map<String, String> valores = new HashMap<>();
        for (String campo : List.of("identificador", "nombre", "telefono", "correo", "direccion")) {
            String valor = ctx.formParam(campo);
            valores.put(campo, valor == null ? "" : valor);
        }
        try {
            proveedores.registrar(new NuevoProveedorDTO(valores.get("identificador"), valores.get("nombre"),
                    valores.get("telefono"), valores.get("correo"), valores.get("direccion")));
            ctx.sessionAttribute(FLASH_OK, "Proveedor registrado correctamente.");
            ctx.redirect("/inventario/proveedores");
        } catch (ReglaNegocioException e) {
            ctx.status(400);
            mostrarFormulario(ctx, valores, e.getMessage());
        } catch (RuntimeException e) {
            registrarErrorInesperado(ctx, e);
            ctx.status(500);
            mostrarFormulario(ctx, valores, mensajeErrorInesperado());
        }
    }

    private void mostrarFormulario(Context ctx, Map<String, String> valores, String mensaje) {
        Map<String, Object> modelo = new HashMap<>();
        modelo.put("valores", valores);
        modelo.put("errorFormulario", mensaje);
        render(ctx, "proveedor-form.jte", "Registrar proveedor", modelo);
    }
}
