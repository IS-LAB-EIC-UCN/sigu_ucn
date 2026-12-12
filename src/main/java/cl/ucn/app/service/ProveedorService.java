package cl.ucn.app.service;

import cl.ucn.app.dto.NuevoProveedorDTO;
import cl.ucn.app.exception.ReglaNegocioException;
import cl.ucn.app.model.Proveedor;
import cl.ucn.app.repository.ProveedorRepository;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** CU06: validación y registro de proveedores, independiente de HTTP y JPA. */
public class ProveedorService {
    private static final Pattern CORREO = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");
    private static final Pattern TELEFONO = Pattern.compile("[+()0-9 .-]{3,30}");
    private final ProveedorRepository proveedores;

    public ProveedorService(ProveedorRepository proveedores) {
        this.proveedores = proveedores;
    }

    public List<Proveedor> listar() {
        return proveedores.listar();
    }

    public Proveedor registrar(NuevoProveedorDTO datos) {
        if (datos == null) {
            throw new ReglaNegocioException("Debe ingresar los datos del proveedor.");
        }
        // Se admite RUT u otro identificador comercial; no se exige un formato de RUT.
        String identificador = campo(datos.identificador(), "identificador", 20, true).toUpperCase(Locale.ROOT);
        // Algunos caracteres se expanden al convertirlos a mayúsculas.
        identificador = campo(identificador, "identificador", 20, true);
        String nombre = campo(datos.nombre(), "nombre", 120, true);
        String telefono = campo(datos.telefono(), "teléfono", 30, false);
        String correo = campo(datos.correo(), "correo", 120, false);
        String direccion = campo(datos.direccion(), "dirección", 200, false);
        if (correo != null && !CORREO.matcher(correo).matches()) {
            throw new ReglaNegocioException("El correo electrónico no tiene un formato válido.");
        }
        if (telefono != null && (!TELEFONO.matcher(telefono).matches()
                || telefono.chars().noneMatch(Character::isDigit))) {
            throw new ReglaNegocioException("El teléfono no tiene un formato válido.");
        }
        if (proveedores.existeIdentificador(identificador)) {
            throw new ReglaNegocioException("Ya existe un proveedor con ese identificador.");
        }
        Proveedor proveedor = new Proveedor(identificador, nombre, telefono, correo, direccion);
        proveedores.guardar(proveedor);
        return proveedor;
    }

    private static String campo(String valor, String nombre, int maximo, boolean obligatorio) {
        String limpio = valor == null ? "" : valor.trim();
        if (limpio.isEmpty()) {
            if (obligatorio) {
                throw new ReglaNegocioException("El campo " + nombre + " es obligatorio.");
            }
            return null;
        }
        if (limpio.length() > maximo) {
            throw new ReglaNegocioException("El campo " + nombre + " no puede superar los " + maximo + " caracteres.");
        }
        return limpio;
    }
}
