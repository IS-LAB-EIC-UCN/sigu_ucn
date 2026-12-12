@import cl.ucn.app.model.Libro
@import cl.ucn.app.model.Ejemplar
@import cl.ucn.app.model.EstadoEjemplar
@import cl.ucn.app.model.CategoriaLibro
@import cl.ucn.app.model.Autor
@import java.util.List

@param String title
@param String usuarioNombre
@param String usuarioRol
@param boolean esBibliotecario
@param List<Libro> libros
@param List<CategoriaLibro> categorias
@param List<Autor> autores
@param String busqueda = ""
@param String mensajeExito = null

@template.layout.main(
title = title,
usuarioNombre = usuarioNombre,
content = @`
    <link rel="stylesheet" href="/css/biblioteca.css">
    <section class="dashboard">
        <h1>Administración del Catálogo (CU-07 / RF-10)</h1>
        <p>Rol activo: <strong>${usuarioRol}</strong></p>

        <nav class="biblio-subnav">
            <a href="/biblioteca">Inicio y Catálogo</a>
            <a href="/biblioteca/historial">Historial de Préstamos</a>
            <a href="/biblioteca/catalogo" class="active">Administrar Catálogo</a>
            <a href="/biblioteca/lectores/estado">Estado de Lector y Multas</a>
        </nav>

        @if(mensajeExito != null)
            <div class="alert-success">${mensajeExito}</div>
        @endif

        <div class="card-grid" style="margin-bottom: 24px;">
            <div class="info-card">
                <h3>Autores</h3>
                <form method="POST" action="/biblioteca/autores" style="display:flex; gap:8px; margin-bottom:14px;">
                    <input type="text" name="nombre" placeholder="Nuevo autor..." required style="flex:1; padding:8px; border:1px solid #c9d2df; border-radius:8px;" />
                    <button type="submit" class="btn-sm">Agregar</button>
                </form>
                @for(Autor a : autores)
                    <form method="POST" action="/biblioteca/autores/${a.getId()}/editar" style="display:flex; gap:6px; margin-bottom:6px;">
                        <input type="text" name="nombre" value="${a.getNombre()}" required style="flex:1; padding:6px; border:1px solid #d7dde8; border-radius:6px;" />
                        <button type="submit" class="btn-sm">Guardar</button>
                    </form>
                @endfor
            </div>

            <div class="info-card">
                <h3>Categorías</h3>
                <form method="POST" action="/biblioteca/categorias" style="display:flex; gap:8px; margin-bottom:14px;">
                    <input type="text" name="nombre" placeholder="Nueva categoría..." required style="flex:1; padding:8px; border:1px solid #c9d2df; border-radius:8px;" />
                    <button type="submit" class="btn-sm">Agregar</button>
                </form>
                @for(CategoriaLibro c : categorias)
                    <form method="POST" action="/biblioteca/categorias/${c.getId()}/editar" style="display:flex; gap:6px; margin-bottom:6px;">
                        <input type="text" name="nombre" value="${c.getNombre()}" required style="flex:1; padding:6px; border:1px solid #d7dde8; border-radius:6px;" />
                        <button type="submit" class="btn-sm">Guardar</button>
                    </form>
                @endfor
            </div>
        </div>

        <div class="info-card">
            <h3>Libros y Ejemplares (HU-07a / HU-07b)</h3>
            <form method="GET" action="/biblioteca/catalogo" style="margin-bottom: 18px; display:flex; gap:10px;">
                <input type="text" name="q" value="${busqueda}" placeholder="Filtrar libro por título, autor o categoría..." style="flex:1; padding:8px 12px; border:1px solid #c9d2df; border-radius:8px;" />
                <button type="submit" class="primary-btn" style="width:auto;">Buscar</button>
            </form>

            @for(Libro libro : libros)
                <div style="border: 1px solid #e2e7ef; border-radius: 10px; padding: 16px; margin-bottom: 18px;">
                    <h4 style="margin-top:0;">${libro.getTitulo()} <small style="color:#666;">(ISBN: ${libro.getIsbn()})</small></h4>

                    <form method="POST" action="/biblioteca/libros/${libro.getId()}/editar" class="filter-bar" style="margin-bottom: 14px;">
                        <div class="filter-field" style="flex:2;">
                            <label>Título:</label>
                            <input type="text" name="titulo" value="${libro.getTitulo()}" required />
                        </div>
                        <div class="filter-field" style="flex:1;">
                            <label>Editorial:</label>
                            <input type="text" name="editorial" value="${libro.getEditorial()}" required />
                        </div>
                        <div class="filter-field" style="width:90px;">
                            <label>Año:</label>
                            <input type="number" name="anio" value="${libro.getAnioPublicacion()}" min="1900" max="2100" required />
                        </div>
                        <div class="filter-field" style="flex:1;">
                            <label>Categoría:</label>
                            <select name="categoriaId" required>
                                @for(CategoriaLibro c : categorias)
                                    <option value="${c.getId()}" selected="${c.getId().equals(libro.getCategoria().getId())}">${c.getNombre()}</option>
                                @endfor
                            </select>
                        </div>
                        <div class="filter-field" style="flex:1;">
                            <label>Autores (Ctrl/Cmd + clic para varios):</label>
                            <select name="autorId" multiple size="3" required>
                                @for(Autor a : autores)
                                    <option value="${a.getId()}" selected="${libro.tieneAutor(a.getId())}">${a.getNombre()}</option>
                                @endfor
                            </select>
                        </div>
                        <button type="submit" class="btn-sm" style="padding: 9px 14px;">Guardar cambios</button>
                    </form>

                    <table class="biblio-table" style="margin-bottom: 12px;">
                        <thead>
                            <tr>
                                <th>Código Inventario</th>
                                <th>Ubicación</th>
                                <th>Estado</th>
                                <th>Acciones sobre Ejemplar (RN-09)</th>
                            </tr>
                        </thead>
                        <tbody>
                            @for(Ejemplar ej : libro.getEjemplares())
                                <tr>
                                    <td><strong>${ej.getCodigoInventario()}</strong></td>
                                    <td>${ej.getUbicacion()}</td>
                                    <td>
                                        @if(ej.getEstado() == EstadoEjemplar.DISPONIBLE)
                                            <span class="badge badge-ok">DISPONIBLE</span>
                                        @elseif(ej.getEstado() == EstadoEjemplar.PRESTADO)
                                            <span class="badge badge-warn">PRESTADO</span>
                                        @elseif(ej.getEstado() == EstadoEjemplar.EN_REPARACION)
                                            <span class="badge badge-danger">EN_REPARACION</span>
                                        @else
                                            <span class="badge badge-muted">DADO_DE_BAJA</span>
                                        @endif
                                    </td>
                                    <td>
                                        @if(ej.getEstado() == EstadoEjemplar.DISPONIBLE)
                                            <form method="POST" action="/biblioteca/ejemplares/${ej.getId()}/estado" style="display:inline;">
                                                <input type="hidden" name="accion" value="REPARACION" />
                                                <button type="submit" class="btn-sm btn-sm-warn">Enviar a reparación</button>
                                            </form>
                                            <form method="POST" action="/biblioteca/ejemplares/${ej.getId()}/estado" style="display:inline;">
                                                <input type="hidden" name="accion" value="BAJA" />
                                                <button type="submit" class="btn-sm btn-sm-danger">Dar de baja</button>
                                            </form>
                                        @elseif(ej.getEstado() == EstadoEjemplar.EN_REPARACION)
                                            <form method="POST" action="/biblioteca/ejemplares/${ej.getId()}/estado" style="display:inline;">
                                                <input type="hidden" name="accion" value="DISPONIBLE" />
                                                <button type="submit" class="btn-sm btn-sm-ok">Reintegrar disponible</button>
                                            </form>
                                            <form method="POST" action="/biblioteca/ejemplares/${ej.getId()}/estado" style="display:inline;">
                                                <input type="hidden" name="accion" value="BAJA" />
                                                <button type="submit" class="btn-sm btn-sm-danger">Dar de baja</button>
                                            </form>
                                        @elseif(ej.getEstado() == EstadoEjemplar.PRESTADO)
                                            <span style="color:#666; font-size:0.85rem;">En préstamo activo (no modificable - RN-09)</span>
                                        @else
                                            <span style="color:#888; font-size:0.85rem;">Ejemplar dado de baja</span>
                                        @endif
                                    </td>
                                </tr>
                            @endfor
                        </tbody>
                    </table>

                    <form method="POST" action="/biblioteca/libros/${libro.getId()}/ejemplares" style="display:flex; gap:8px; align-items:center;">
                        <input type="text" name="codigoInventario" placeholder="Nuevo código (ej: EJ-NUEVO-01)" required style="padding:6px 10px; border:1px solid #c9d2df; border-radius:6px;" />
                        <input type="text" name="ubicacion" placeholder="Ubicación (ej: Estante A1)" required style="padding:6px 10px; border:1px solid #c9d2df; border-radius:6px;" />
                        <button type="submit" class="btn-sm btn-sm-ok">+ Agregar ejemplar</button>
                    </form>
                </div>
            @endfor
        </div>
    </section>
`
)
