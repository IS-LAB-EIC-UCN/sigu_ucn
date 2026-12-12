@import java.util.List
@import cl.ucn.app.model.Proveedor

@param String title
@param String usuarioNombre
@param String rol
@param String flashOk = null
@param String flashError = null
@param List<Proveedor> proveedores

@template.inventario.layout(
title = title, usuarioNombre = usuarioNombre, rol = rol,
flashOk = flashOk, flashError = flashError,
content = @`
    <h2>Proveedores</h2>
    <p><a class="inv-btn" href="/inventario/proveedores/nuevo">Registrar proveedor</a></p>
    @if(proveedores.isEmpty())
        <p>No existen proveedores registrados.</p>
    @else
        <div class="inv-tabla-contenedor">
            <table class="inv-tabla">
                <thead><tr><th>Identificador</th><th>Nombre</th><th>Teléfono</th><th>Correo</th><th>Dirección</th></tr></thead>
                <tbody>
                @for(Proveedor p : proveedores)
                    <tr>
                        <td>${p.getIdentificador()}</td><td>${p.getNombre()}</td>
                        <td>${p.getTelefono()}</td><td>${p.getCorreo()}</td><td>${p.getDireccion()}</td>
                    </tr>
                @endfor
                </tbody>
            </table>
        </div>
    @endif
`
)
