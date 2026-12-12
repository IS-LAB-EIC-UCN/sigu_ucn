@import cl.ucn.app.model.Libro
@import cl.ucn.app.model.Ejemplar
@import cl.ucn.app.model.Lector
@import cl.ucn.app.model.Prestamo
@import cl.ucn.app.model.Multa
@import cl.ucn.app.model.CategoriaLibro
@import cl.ucn.app.model.Autor
@import java.time.LocalDate
@import java.util.List
@import java.util.Collections

@param String title
@param String usuarioNombre
@param String usuarioRol
@param boolean esBibliotecario
@param List<Libro> libros
@param String busqueda
@param Lector lector = null
@param List<Prestamo> prestamosActivos = null
@param List<Multa> multasPendientes = null
@param long totalAdeudado = 0L
@param LocalDate hoy = LocalDate.now()
@param List<CategoriaLibro> categorias = Collections.emptyList()
@param List<Autor> autores = Collections.emptyList()
@param List<Lector> lectoresRegistrados = Collections.emptyList()
@param String mensajeExito = null

@template.layout.main(
title = title,
usuarioNombre = usuarioNombre,
content = @`
    <link rel="stylesheet" href="/css/biblioteca.css">
    <section class="dashboard">
        <h1>Sistema de Gestión de Biblioteca (Grupo 2)</h1>
        <p>Rol activo: <strong>${usuarioRol}</strong></p>

        <nav class="biblio-subnav">
            <a href="/biblioteca" class="active">Inicio y Catálogo</a>
            <a href="/biblioteca/historial">Historial de Préstamos</a>
            @if(esBibliotecario)
                <a href="/biblioteca/catalogo">Administrar Catálogo</a>
                <a href="/biblioteca/lectores/estado">Estado de Lector y Multas</a>
            @endif
        </nav>

        @if(mensajeExito != null)
            <div class="alert-success">${mensajeExito}</div>
        @endif

        @if(!esBibliotecario && lector != null)
            <div class="info-card" style="margin-bottom: 20px; border-left: 5px solid #1f3b73;">
                <h3>Mi Estado de Lector (CU-09 / RF-12)</h3>
                <p><strong>Nombre:</strong> ${lector.getNombre()} | <strong>RUT:</strong> ${lector.getRut()} | <strong>Tipo:</strong> ${lector.getTipo().name()} (Plazo: ${lector.getTipo().getDiasPlazo()} días, Límite: ${lector.getTipo().getMaxPrestamos()} préstamos)</p>
                <p>
                    <strong>Estado:</strong>
                    @if(lector.estaHabilitado())
                        <span class="badge badge-ok">HABILITADO</span>
                    @else
                        <span class="badge badge-danger">BLOQUEADO</span> (Debe regularizar multas pendientes en el mesón)
                    @endif
                    &nbsp;|&nbsp;
                    <strong>Total adeudado:</strong> $${totalAdeudado}
                </p>

                @if(multasPendientes != null && !multasPendientes.isEmpty())
                    <h4 style="color: #8f1d1d; margin-top: 10px;">Multas Pendientes</h4>
                    <ul>
                        @for(Multa m : multasPendientes)
                            <li>Multa #${m.getId()} - Días de atraso: ${m.getDiasAtraso()} - Monto: $${m.getMonto()} (Generada: ${m.getFechaGeneracion().toString()})</li>
                        @endfor
                    </ul>
                @endif

                @if(prestamosActivos != null && !prestamosActivos.isEmpty())
                    <h4 style="margin-top: 10px;">Mis Préstamos Activos</h4>
                    <ul>
                        @for(Prestamo p : prestamosActivos)
                            <li>
                                <strong>${p.getEjemplar().getLibro().getTitulo()}</strong> (${p.getEjemplar().getCodigoInventario()}) -
                                Fecha límite: ${p.getFechaLimite().toString()}
                                @if(p.estaVencido(hoy))
                                    <span class="badge badge-danger">VENCIDO</span>
                                @endif
                            </li>
                        @endfor
                    </ul>
                @endif
            </div>
        @endif

        @if(esBibliotecario)
            <div class="card-grid" style="margin-bottom: 25px;">
                <div class="info-card">
                    <h3>Registrar Lector (CU-05 / RF-01)</h3>
                    <form method="POST" action="/biblioteca/lectores">
                        <div class="form-group">
                            <label>RUT (con dígito verificador):</label>
                            <input type="text" name="rut" placeholder="Ej: 12.345.678-5" required />
                        </div>
                        <div class="form-group">
                            <label>Nombre completo:</label>
                            <input type="text" name="nombre" placeholder="Nombre y Apellido" required />
                        </div>
                        <div class="form-group">
                            <label>Correo institucional:</label>
                            <input type="email" name="correo" placeholder="usuario@sigu.cl" required />
                        </div>
                        <div class="form-group">
                            <label>Tipo de Lector:</label>
                            <select name="tipo" style="width: 100%; padding: 10px; border: 1px solid #c9d2df; border-radius: 8px;" required>
                                <option value="ESTUDIANTE">Estudiante (7 días, máx. 3)</option>
                                <option value="DOCENTE">Docente (14 días, máx. 5)</option>
                                <option value="FUNCIONARIO">Funcionario (10 días, máx. 3)</option>
                            </select>
                        </div>
                        <button type="submit" class="primary-btn">Registrar Lector</button>
                    </form>
                </div>

                <div class="info-card">
                    <h3>Registrar Libro y Ejemplares (CU-06 / RF-02)</h3>
                    <form method="POST" action="/biblioteca/libros">
                        <div class="form-group">
                            <label>ISBN (10 o 13 dígitos):</label>
                            <input type="text" name="isbn" placeholder="Ej: 978-0134685991" required />
                        </div>
                        <div class="form-group">
                            <label>Título:</label>
                            <input type="text" name="titulo" placeholder="Ej: Effective Java" required />
                        </div>
                        <div class="form-group">
                            <label>Editorial y Año:</label>
                            <div style="display: flex; gap: 8px;">
                                <input type="text" name="editorial" placeholder="Editorial" required />
                                <input type="number" name="anio" placeholder="2018" min="1900" max="2100" required />
                            </div>
                        </div>
                        <div class="form-group">
                            <label>Categoría y Autor:</label>
                            <div style="display: flex; gap: 8px;">
                                <select name="categoriaId" style="flex: 1; padding: 8px; border: 1px solid #c9d2df; border-radius: 8px;" required>
                                    @for(CategoriaLibro c : categorias)
                                        <option value="${c.getId()}">${c.getNombre()}</option>
                                    @endfor
                                </select>
                                <select name="autorId" style="flex: 1; padding: 8px; border: 1px solid #c9d2df; border-radius: 8px;" required>
                                    @for(Autor a : autores)
                                        <option value="${a.getId()}">${a.getNombre()}</option>
                                    @endfor
                                </select>
                            </div>
                        </div>
                        <div class="form-group">
                            <label>Cantidad de Ejemplares y Ubicación:</label>
                            <div style="display: flex; gap: 8px;">
                                <input type="number" name="cantidad" value="1" min="1" max="50" required />
                                <input type="text" name="ubicacion" placeholder="Estante A3" required />
                            </div>
                        </div>
                        <button type="submit" class="primary-btn">Incorporar al Catálogo</button>
                    </form>
                </div>

                <div class="info-card">
                    <h3>Mesón: Devolución (CU-02) y Multas (CU-03)</h3>
                    <form method="POST" action="/biblioteca/devoluciones" style="margin-bottom: 18px; padding-bottom: 14px; border-bottom: 1px solid #eee;">
                        <div class="form-group">
                            <label>Código de Inventario devuelto:</label>
                            <input type="text" name="codigoInventario" placeholder="Ej: EJ-RF-001" required />
                        </div>
                        <div class="form-group">
                            <label>
                                <input type="checkbox" name="danado" value="true" /> Ejemplar dañado (enviar a reparación)
                            </label>
                        </div>
                        <button type="submit" class="primary-btn">Registrar Devolución</button>
                    </form>

                    <form method="POST" action="/biblioteca/multas/pago">
                        <div class="form-group">
                            <label>ID de la Multa a cobrar:</label>
                            <input type="number" name="multaId" placeholder="Ej: 1" required />
                        </div>
                        <button type="submit" class="primary-btn">Registrar Pago y Desbloquear</button>
                    </form>
                </div>
            </div>

            @if(lectoresRegistrados != null && !lectoresRegistrados.isEmpty())
                <div class="info-card" style="margin-bottom: 25px;">
                    <h3>Lectores Registrados en el Sistema</h3>
                    <table class="biblio-table">
                        <thead>
                            <tr>
                                <th>RUT</th>
                                <th>Nombre</th>
                                <th>Correo</th>
                                <th>Tipo</th>
                                <th>Estado</th>
                                <th>Acciones</th>
                            </tr>
                        </thead>
                        <tbody>
                            @for(Lector l : lectoresRegistrados)
                                <tr>
                                    <td>${l.getRut()}</td>
                                    <td>${l.getNombre()}</td>
                                    <td>${l.getCorreo()}</td>
                                    <td>${l.getTipo().name()}</td>
                                    <td>
                                        @if(l.estaHabilitado())
                                            <span class="badge badge-ok">HABILITADO</span>
                                        @else
                                            <span class="badge badge-danger">BLOQUEADO</span>
                                        @endif
                                    </td>
                                    <td>
                                        <a class="btn-sm" href="/biblioteca/lectores/estado?rut=${l.getRut()}">Estado y Multas</a>
                                        <a class="btn-sm" href="/biblioteca/historial?rut=${l.getRut()}">Historial</a>
                                    </td>
                                </tr>
                            @endfor
                        </tbody>
                    </table>
                </div>
            @endif
        @endif

        <div class="info-card">
            <h3>Catálogo de Libros y Búsqueda (CU-04 / RF-03)</h3>
            <form method="GET" action="/biblioteca" style="margin-bottom: 20px; display: flex; gap: 10px;">
                <input type="text" name="q" value="${busqueda}" placeholder="Buscar por título, autor o categoría..." style="flex: 1; padding: 8px 12px; border: 1px solid #c9d2df; border-radius: 8px;" />
                <button type="submit" class="primary-btn" style="width: auto;">Buscar</button>
            </form>

            <table class="biblio-table">
                <thead>
                    <tr>
                        <th>ISBN</th>
                        <th>Título</th>
                        <th>Autor(es)</th>
                        <th>Categoría</th>
                        <th>Disponibilidad</th>
                        <th>Acción</th>
                    </tr>
                </thead>
                <tbody>
                    @if(libros.isEmpty())
                        <tr>
                            <td colspan="6" style="padding: 14px; text-align: center; color: #777;">No se encontraron libros en el catálogo.</td>
                        </tr>
                    @else
                        @for(Libro libro : libros)
                            <tr>
                                <td>${libro.getIsbn()}</td>
                                <td><strong>${libro.getTitulo()}</strong> (${libro.getAnioPublicacion()})</td>
                                <td>
                                    @for(Autor a : libro.getAutores())
                                        <div>${a.getNombre()}</div>
                                    @endfor
                                </td>
                                <td>${libro.getCategoria().getNombre()}</td>
                                <td>${libro.contarDisponibles()} disponibles</td>
                                <td>
                                    @if(!esBibliotecario && libro.contarDisponibles() > 0 && lector != null && lector.estaHabilitado())
                                        @for(Ejemplar ej : libro.getEjemplares())
                                            @if(ej.estaDisponible())
                                                <form method="POST" action="/biblioteca/prestamos" style="display:inline-block; margin-bottom:4px;">
                                                    <input type="hidden" name="ejemplarId" value="${ej.getId()}" />
                                                    <button type="submit" class="btn-sm">Solicitar (${ej.getCodigoInventario()})</button>
                                                </form>
                                            @endif
                                        @endfor
                                    @elseif(!esBibliotecario && lector != null && !lector.estaHabilitado())
                                        <span class="badge badge-danger">Bloqueado por multas</span>
                                    @elseif(esBibliotecario)
                                        <a class="btn-sm" href="/biblioteca/catalogo?q=${java.net.URLEncoder.encode(libro.getTitulo(), java.nio.charset.StandardCharsets.UTF_8)}">Administrar</a>
                                    @else
                                        <span style="color: #888; font-size: 0.85rem;">Sin disponibles</span>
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
