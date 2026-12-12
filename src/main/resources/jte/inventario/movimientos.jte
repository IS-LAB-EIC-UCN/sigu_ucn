@import java.util.List
@import cl.ucn.app.model.MovimientoInventario
@import cl.ucn.app.util.FechasInventario

@param String title
@param String usuarioNombre
@param String rol
@param String flashOk = null
@param String flashError = null
@param List<MovimientoInventario> movimientos
@param String tipoSeleccionado = ""

@template.inventario.layout(
title = title, usuarioNombre = usuarioNombre, rol = rol,
flashOk = flashOk, flashError = flashError,
content = @`
    <h2>Movimientos de inventario</h2>

    <form method="get" action="/inventario/movimientos" class="inv-filtros">
        <div class="form-group">
            <label for="tipo">Tipo</label>
            <select id="tipo" name="tipo">
                <option value="">Todos</option>
                <option value="ENTRADA" selected="${"ENTRADA".equals(tipoSeleccionado)}">Entradas</option>
                <option value="SALIDA" selected="${"SALIDA".equals(tipoSeleccionado)}">Salidas</option>
            </select>
        </div>
        <button type="submit" class="inv-btn">Filtrar</button>
    </form>

    @if(movimientos.isEmpty())
        <p class="inv-vacio">
            @if(tipoSeleccionado.isEmpty())
                No existen movimientos registrados.
            @else
                No se encontraron movimientos para el filtro seleccionado.
            @endif
        </p>
    @else
        <table class="inv-tabla">
            <thead>
            <tr>
                <th>N°</th>
                <th>Fecha</th>
                <th>Insumo</th>
                <th>Tipo</th>
                <th>Cantidad</th>
                <th>Responsable</th>
            </tr>
            </thead>
            <tbody>
            @for(MovimientoInventario m : movimientos)
                <tr>
                    <td>${m.getId()}</td>
                    <td>${FechasInventario.formatear(m.getFecha())}</td>
                    <td>${m.getInsumo().getCodigo()} - ${m.getInsumo().getNombre()}</td>
                    <td>
                        <span class="inv-badge ${m.getTipo().name().equals("ENTRADA") ? "inv-badge-ok" : "inv-badge-alerta"}">${m.getTipo().name()}</span>
                    </td>
                    <td>${m.getCantidad()}</td>
                    <td>${m.getUsuario().getNombre()}</td>
                </tr>
            @endfor
            </tbody>
        </table>
    @endif
`
)