@import cl.ucn.app.dto.EstadoLectorDTO
@import cl.ucn.app.model.Multa
@import cl.ucn.app.model.Prestamo
@import java.time.LocalDate

@param String title
@param String usuarioNombre
@param String usuarioRol
@param boolean esBibliotecario
@param String rutBuscado = ""
@param EstadoLectorDTO estadoLector = null
@param String mensajeExito = null
@param LocalDate hoy = LocalDate.now()

@template.layout.main(
title = title,
usuarioNombre = usuarioNombre,
content = @`
    <link rel="stylesheet" href="/css/biblioteca.css">
    <section class="dashboard">
        <h1>Estado del Lector y Pago de Multas (CU-03, CU-09 / RF-11, RF-12)</h1>
        <p>Rol activo: <strong>${usuarioRol}</strong></p>

        <nav class="biblio-subnav">
            <a href="/biblioteca">Inicio y Catálogo</a>
            <a href="/biblioteca/historial">Historial de Préstamos</a>
            <a href="/biblioteca/catalogo">Administrar Catálogo</a>
            <a href="/biblioteca/lectores/estado" class="active">Estado de Lector y Multas</a>
        </nav>

        @if(mensajeExito != null)
            <div class="alert-success">${mensajeExito}</div>
        @endif

        <div class="info-card" style="margin-bottom: 20px;">
            <h3>Consultar Lector por RUT</h3>
            <form method="GET" action="/biblioteca/lectores/estado" style="display:flex; gap:10px;">
                <input type="text" name="rut" value="${rutBuscado}" placeholder="Ej: 22.222.222-2 o 33.333.333-3" required style="flex:1; padding:8px 12px; border:1px solid #c9d2df; border-radius:8px;" />
                <button type="submit" class="primary-btn" style="width:auto;">Consultar</button>
            </form>
        </div>

        @if(estadoLector != null)
            <div class="info-card" style="margin-bottom: 20px; border-left: 5px solid #1f3b73;">
                <h3>${estadoLector.getLector().getNombre()} (${estadoLector.getLector().getRut()})</h3>
                <p>
                    <strong>Correo:</strong> ${estadoLector.getLector().getCorreo()} |
                    <strong>Tipo:</strong> ${estadoLector.getLector().getTipo().name()}
                    (Plazo: ${estadoLector.getLector().getTipo().getDiasPlazo()} días, Máx: ${estadoLector.getLector().getTipo().getMaxPrestamos()})
                </p>
                <p>
                    <strong>Estado:</strong>
                    @if(estadoLector.getLector().estaHabilitado())
                        <span class="badge badge-ok">HABILITADO</span>
                    @else
                        <span class="badge badge-danger">BLOQUEADO</span>
                    @endif
                    &nbsp;|&nbsp;
                    <strong>Total adeudado:</strong> $${estadoLector.getTotalAdeudado()}
                </p>
            </div>

            <div class="card-grid">
                <div class="info-card">
                    <h3>Multas Pendientes (CU-03)</h3>
                    @if(estadoLector.getMultasPendientes().isEmpty())
                        <p style="color:#666;">Este lector no tiene multas pendientes.</p>
                    @else
                        <table class="biblio-table">
                            <thead>
                                <tr>
                                    <th>ID</th>
                                    <th>Días Atraso</th>
                                    <th>Monto</th>
                                    <th>Generada</th>
                                    <th>Acción</th>
                                </tr>
                            </thead>
                            <tbody>
                                @for(Multa m : estadoLector.getMultasPendientes())
                                    <tr>
                                        <td>#${m.getId()}</td>
                                        <td>${m.getDiasAtraso()}</td>
                                        <td><strong>$${m.getMonto()}</strong></td>
                                        <td>${m.getFechaGeneracion().toString()}</td>
                                        <td>
                                            <form method="POST" action="/biblioteca/multas/pago">
                                                <input type="hidden" name="multaId" value="${m.getId()}" />
                                                <input type="hidden" name="rutRetorno" value="${estadoLector.getLector().getRut()}" />
                                                <button type="submit" class="btn-sm btn-sm-ok">Registrar Pago</button>
                                            </form>
                                        </td>
                                    </tr>
                                @endfor
                            </tbody>
                        </table>
                    @endif
                </div>

                <div class="info-card">
                    <h3>Préstamos Activos (CU-09)</h3>
                    @if(estadoLector.getPrestamosActivos().isEmpty())
                        <p style="color:#666;">Este lector no tiene préstamos activos.</p>
                    @else
                        <table class="biblio-table">
                            <thead>
                                <tr>
                                    <th>Libro / Ejemplar</th>
                                    <th>Préstamo</th>
                                    <th>Fecha Límite</th>
                                    <th>Situación</th>
                                </tr>
                            </thead>
                            <tbody>
                                @for(Prestamo p : estadoLector.getPrestamosActivos())
                                    <tr>
                                        <td>
                                            <strong>${p.getEjemplar().getLibro().getTitulo()}</strong><br>
                                            <small>${p.getEjemplar().getCodigoInventario()}</small>
                                        </td>
                                        <td>${p.getFechaPrestamo().toString()}</td>
                                        <td>${p.getFechaLimite().toString()}</td>
                                        <td>
                                            @if(p.estaVencido(hoy))
                                                <span class="badge badge-danger">VENCIDO</span>
                                            @else
                                                <span class="badge badge-ok">AL DÍA</span>
                                            @endif
                                        </td>
                                    </tr>
                                @endfor
                            </tbody>
                        </table>
                    @endif
                </div>
            </div>
        @endif
    </section>
`
)
