@import java.util.List
@import cl.ucn.app.model.Equipo
@import cl.ucn.app.model.Prestamo
@import cl.ucn.app.model.Usuario
@import cl.ucn.app.util.FechasInventario

@param String title
@param String usuarioNombre
@param String rol
@param String flashOk = null
@param String flashError = null
@param List<Prestamo> prestamos
@param List<Equipo> equipos
@param List<Usuario> usuarios
@param String equipoSeleccionado = ""
@param String usuarioSeleccionado = ""
@param boolean hayFiltros = false
@param String errorFiltro = null

@template.inventario.layout(
title = title, usuarioNombre = usuarioNombre, rol = rol,
flashOk = flashOk, flashError = flashError,
content = @`
    <h2>Historial de préstamos</h2>

    <form method="get" action="/inventario/prestamos/historial" class="inv-filtros">
        <div class="form-group">
            <label for="equipo">Equipo</label>
            <select id="equipo" name="equipo">
                <option value="">Todos</option>
                @for(Equipo e : equipos)
                    <option value="${e.getId()}" selected="${String.valueOf(e.getId()).equals(equipoSeleccionado)}">${e.getCodigo()} - ${e.getNombre()}</option>
                @endfor
            </select>
        </div>
        <div class="form-group">
            <label for="usuario">Usuario</label>
            <select id="usuario" name="usuario">
                <option value="">Todos</option>
                @for(Usuario u : usuarios)
                    <option value="${u.getId()}" selected="${String.valueOf(u.getId()).equals(usuarioSeleccionado)}">${u.getNombre()}</option>
                @endfor
            </select>
        </div>
        <button type="submit" class="inv-btn">Filtrar</button>
        <a href="/inventario/prestamos/historial" class="inv-btn inv-btn-secundario">Limpiar</a>
    </form>

    @if(errorFiltro != null)
        <div class="inv-alerta inv-alerta-error" role="alert">${errorFiltro}</div>
    @endif

    @if(prestamos.isEmpty())
        <p class="inv-vacio">
            @if(!hayFiltros)
                No existen préstamos registrados.
            @else
                No se encontraron préstamos para el filtro seleccionado.
            @endif
        </p>
    @else
        <table class="inv-tabla">
            <thead>
            <tr>
                <th>Equipo</th>
                <th>Solicitante</th>
                <th>Fecha de préstamo</th>
                <th>Estado</th>
                <th>Fecha de devolución</th>
                <th>Recibido por</th>
            </tr>
            </thead>
            <tbody>
            @for(Prestamo p : prestamos)
                <tr>
                    <td>${p.getEquipo().getCodigo()} - ${p.getEquipo().getNombre()}</td>
                    <td>${p.getUsuario().getNombre()}</td>
                    <td>${FechasInventario.formatear(p.getFechaPrestamo())}</td>
                    <td><span class="inv-badge">${p.getEstado().name()}</span></td>
                    <td>${FechasInventario.formatear(p.getFechaDevolucion())}</td>
                    <td>${p.getDevueltoPor() == null ? "—" : p.getDevueltoPor().getNombre()}</td>
                </tr>
            @endfor
            </tbody>
        </table>
        <p class="inv-total">${prestamos.size()} préstamo(s)</p>
    @endif
`
)