@import java.util.List
@import cl.ucn.app.model.Insumo

@param String title
@param String usuarioNombre
@param String rol
@param String flashOk = null
@param String flashError = null
@param List<Insumo> insumos
@param boolean esAdmin = false

@template.inventario.layout(
title = title, usuarioNombre = usuarioNombre, rol = rol,
flashOk = flashOk, flashError = flashError,
content = @`
    <h2>Gestionar stock de insumos</h2>
    <p class="inv-ayuda">
        Registre el stock inicial una sola vez; luego use entradas y salidas.
        Cada entrada y salida queda registrada en el historial de movimientos.
    </p>

    @if(insumos.isEmpty())
        <p class="inv-vacio">No hay insumos registrados.</p>
    @else
        <table class="inv-tabla">
            <thead>
            <tr>
                <th>Código</th>
                <th>Insumo</th>
                <th>Stock actual</th>
                <th>Mínimo</th>
                <th>Estado</th>
                <th>Operación</th>
                @if(esAdmin)
                    <th>Stock mínimo</th>
                @endif
            </tr>
            </thead>
            <tbody>
            @for(Insumo i : insumos)
                <tr class="${i.tieneStockBajo() ? "inv-fila-alerta" : null}">
                    <td>${i.getCodigo()}</td>
                    <td>${i.getNombre()}<br><small>${i.getCategoria().getNombre()}</small></td>
                    <td><strong>${i.getStockActual()}</strong></td>
                    <td>${i.getStockMinimo()}</td>
                    <td>
                        @if(!i.getStockInicializado())
                            <span class="inv-badge inv-badge-gris">Sin stock inicial</span>
                        @elseif(i.tieneStockBajo())
                            <span class="inv-badge inv-badge-alerta">Stock bajo</span>
                        @else
                            <span class="inv-badge inv-badge-ok">OK</span>
                        @endif
                    </td>
                    <td>
                        @if(!i.getStockInicializado())
                            <form method="post" action="/inventario/stock/${i.getId()}/inicial" class="inv-form-linea">
                                <input type="number" name="cantidad" min="0" max="100000" required placeholder="Cantidad">
                                <button type="submit" class="inv-btn">Registrar stock inicial</button>
                            </form>
                        @else
                            <form method="post" action="/inventario/stock/${i.getId()}/entrada" class="inv-form-linea">
                                <input type="number" name="cantidad" min="1" max="100000" required placeholder="Cant.">
                                <button type="submit" class="inv-btn">Entrada</button>
                            </form>
                            <form method="post" action="/inventario/stock/${i.getId()}/salida" class="inv-form-linea">
                                <input type="number" name="cantidad" min="1" max="100000" required placeholder="Cant.">
                                <button type="submit" class="inv-btn inv-btn-peligro">Salida</button>
                            </form>
                        @endif
                    </td>
                    @if(esAdmin)
                        <td>
                            <form method="post" action="/inventario/stock/${i.getId()}/minimo" class="inv-form-linea">
                                <input type="number" name="stockMinimo" min="0" max="100000" required value="${i.getStockMinimo()}">
                                <button type="submit" class="inv-btn inv-btn-secundario">Guardar</button>
                            </form>
                        </td>
                    @endif
                </tr>
            @endfor
            </tbody>
        </table>
    @endif
`
)