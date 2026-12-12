@import cl.ucn.app.model.Prestamo
@import cl.ucn.app.model.EstadoPrestamo
@import java.time.LocalDate
@import java.util.List

@param String title
@param String usuarioNombre
@param String usuarioRol
@param boolean esBibliotecario
@param List<Prestamo> prestamos
@param String rutFiltro = ""
@param String codigoFiltro = ""
@param String estadoFiltro = ""
@param String fechaDesde = ""
@param String fechaHasta = ""
@param LocalDate hoy = LocalDate.now()

@template.layout.main(
title = title,
usuarioNombre = usuarioNombre,
content = @`
    <link rel="stylesheet" href="/css/biblioteca.css">
    <section class="dashboard">
        <h1>Historial de Préstamos (CU-08 / RF-09)</h1>
        <p>Rol activo: <strong>${usuarioRol}</strong></p>

        <nav class="biblio-subnav">
            <a href="/biblioteca">Inicio y Catálogo</a>
            <a href="/biblioteca/historial" class="active">Historial de Préstamos</a>
            @if(esBibliotecario)
                <a href="/biblioteca/catalogo">Administrar Catálogo</a>
                <a href="/biblioteca/lectores/estado">Estado de Lector y Multas</a>
            @endif
        </nav>

        <div class="info-card">
            <h3>Filtros de Búsqueda</h3>
            <form method="GET" action="/biblioteca/historial" class="filter-bar">
                @if(esBibliotecario)
                    <div class="filter-field">
                        <label>RUT Lector:</label>
                        <input type="text" name="rut" value="${rutFiltro}" placeholder="Ej: 33.333.333-3" />
                    </div>
                    <div class="filter-field">
                        <label>Código Ejemplar:</label>
                        <input type="text" name="codigo" value="${codigoFiltro}" placeholder="Ej: EJ-CC-001" />
                    </div>
                @endif
                <div class="filter-field">
                    <label>Estado:</label>
                    <select name="estado">
                        <option value="">Todos</option>
                        <option value="ACTIVO" selected="${"ACTIVO".equals(estadoFiltro)}">ACTIVO</option>
                        <option value="DEVUELTO" selected="${"DEVUELTO".equals(estadoFiltro)}">DEVUELTO</option>
                    </select>
                </div>
                <div class="filter-field">
                    <label>Desde:</label>
                    <input type="date" name="fechaDesde" value="${fechaDesde}" />
                </div>
                <div class="filter-field">
                    <label>Hasta:</label>
                    <input type="date" name="fechaHasta" value="${fechaHasta}" />
                </div>
                <button type="submit" class="primary-btn" style="width: auto;">Filtrar</button>
                <a href="/biblioteca/historial" class="btn-sm badge-muted" style="padding: 9px 12px;">Limpiar</a>
            </form>

            <table class="biblio-table">
                <thead>
                    <tr>
                        <th>ID</th>
                        @if(esBibliotecario)
                            <th>Lector</th>
                        @endif
                        <th>Libro y Ejemplar</th>
                        <th>Préstamo</th>
                        <th>Fecha Límite</th>
                        <th>Devolución</th>
                        <th>Estado</th>
                        <th>Multa Asociada</th>
                    </tr>
                </thead>
                <tbody>
                    @if(prestamos.isEmpty())
                        <tr>
                            <td colspan="8" style="text-align:center; color:#777; padding: 16px;">No se encontraron préstamos con los filtros aplicados.</td>
                        </tr>
                    @else
                        @for(Prestamo p : prestamos)
                            <tr>
                                <td>#${p.getId()}</td>
                                @if(esBibliotecario)
                                    <td>${p.getLector().getNombre()}<br><small>${p.getLector().getRut()}</small></td>
                                @endif
                                <td>
                                    <strong>${p.getEjemplar().getLibro().getTitulo()}</strong><br>
                                    <small>${p.getEjemplar().getCodigoInventario()}</small>
                                </td>
                                <td>${p.getFechaPrestamo().toString()}</td>
                                <td>${p.getFechaLimite().toString()}</td>
                                <td>${p.getFechaDevolucion() != null ? p.getFechaDevolucion().toString() : "-"}</td>
                                <td>
                                    @if(p.getEstado() == EstadoPrestamo.DEVUELTO)
                                        <span class="badge badge-ok">DEVUELTO</span>
                                    @elseif(p.estaVencido(hoy))
                                        <span class="badge badge-danger">ACTIVO (VENCIDO)</span>
                                    @else
                                        <span class="badge badge-warn">ACTIVO</span>
                                    @endif
                                </td>
                                <td>
                                    @if(p.getMulta() != null)
                                        $${p.getMulta().getMonto()} (${p.getMulta().getDiasAtraso()} días) -
                                        @if(p.getMulta().estaPendiente())
                                            <span class="badge badge-danger">PENDIENTE</span>
                                        @else
                                            <span class="badge badge-ok">PAGADA</span>
                                        @endif
                                    @else
                                        <span style="color:#888;">Sin multa</span>
                                    @endif
                                </td>
                            </tr>
                        @endfor
                    @endif
                </tbody>
            </table>
        </div>
    </section>
`
)
