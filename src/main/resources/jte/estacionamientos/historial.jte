
@import java.util.List
@import cl.ucn.app.model.Usuario
@import cl.ucn.app.service.HistorialEstacionamientoService.Historial
@import cl.ucn.app.service.HistorialEstacionamientoService.ReservaHistorial
@import cl.ucn.app.service.HistorialEstacionamientoService.OcupacionHistorial
@import java.time.format.DateTimeFormatter

@param String usuarioNombre
@param Historial historial
@param List<Usuario> usuarios
@param String usuarioFiltro
@param String patente
@param String fechaDesde
@param String fechaHasta
@param String error

@template.layout.main(
    title = "Historial de estacionamientos (HU-08)",
    usuarioNombre = usuarioNombre,
    content = @`
        <section class="dashboard">
            <a href="/estacionamientos/vehiculos/nuevo">
                ← Volver al menú de estacionamientos
            </a>
            <h1>Historial de estacionamientos (HU-08)</h1>
            <p>Consulta las reservas y los movimientos de entrada y salida de vehículos.</p>

            @if(!error.isBlank())
                <div class="error-message">${error}</div>
            @endif

            <section class="info-card">
                <h2>Filtros de búsqueda</h2>

                <form method="GET" action="/estacionamientos/historial">
                    @if(historial.puedeVerTodos())
                        <label for="usuarioId">Usuario</label>
                        <select name="usuarioId" id="usuarioId">
                            <option value="">Todos los usuarios</option>
                            @for(Usuario usuario : usuarios)
                                <option value="${usuario.getId()}"
                                    selected="${String.valueOf(usuario.getId()).equals(usuarioFiltro)}">
                                    ${usuario.getNombre()}
                                </option>
                            @endfor
                        </select>
                    @endif

                    <label for="patente">Patente</label>
                    <input
                        type="text"
                        id="patente"
                        name="patente"
                        value="${patente}"
                        placeholder="Ej: ABCD12">

                    <label for="fechaDesde">Desde</label>
                    <input
                        type="date"
                        id="fechaDesde"
                        name="fechaDesde"
                        value="${fechaDesde}">

                    <label for="fechaHasta">Hasta</label>
                    <input
                        type="date"
                        id="fechaHasta"
                        name="fechaHasta"
                        value="${fechaHasta}">

                    <button type="submit">Buscar</button>
                    <a href="/estacionamientos/historial">Limpiar filtros</a>
                </form>
            </section>

            <section class="info-card" style="overflow-x:auto;">
                <h2>Reservas</h2>

                @if(historial.reservas().isEmpty())
                    <p>No se encontraron reservas.</p>
                @else
                    <table>
                        <thead>
                            <tr>
                                <th>ID</th>
                                @if(historial.puedeVerTodos())
                                    <th>Usuario</th>
                                @endif
                                <th>Patente</th>
                                <th>Estacionamiento</th>
                                <th>Inicio reservado</th>
                                <th>Fin reservado</th>
                                <th>Estado</th>
                            </tr>
                        </thead>
                        <tbody>
                            @for(ReservaHistorial reserva : historial.reservas())
                                <tr>
                                    <td>${reserva.id()}</td>
                                    @if(historial.puedeVerTodos())
                                        <td>${reserva.nombreUsuario()}</td>
                                    @endif
                                    <td>${reserva.patente()}</td>
                                    <td>${reserva.codigoEstacionamiento()}</td>
                                    <td>${reserva.inicio().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))}</td>
                                    <td>${reserva.fin().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))}</td>
                                    <td>${reserva.estado()}</td>
                                </tr>
                            @endfor
                        </tbody>
                    </table>
                @endif
            </section>

            <section class="info-card" style="overflow-x:auto;">
                <h2>Ingresos y salidas</h2>

                @if(historial.ocupaciones().isEmpty())
                    <p>No se encontraron registros de ocupación.</p>
                @else
                    <table>
                        <thead>
                            <tr>
                                <th>ID</th>
                                @if(historial.puedeVerTodos())
                                    <th>Usuario</th>
                                @endif
                                <th>Patente</th>
                                <th>Estacionamiento</th>
                                <th>Ingreso real</th>
                                <th>Salida real</th>
                                <th>Duración</th>
                                <th>Situación</th>
                            </tr>
                        </thead>
                        <tbody>
                            @for(OcupacionHistorial ocupacion : historial.ocupaciones())
                                <tr>
                                    <td>${ocupacion.id()}</td>
                                    @if(historial.puedeVerTodos())
                                        <td>${ocupacion.nombreUsuario()}</td>
                                    @endif
                                    <td>${ocupacion.patente()}</td>
                                    <td>${ocupacion.codigoEstacionamiento()}</td>
                                    <td>${ocupacion.ingreso().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))}</td>
                                    <td>
                                        @if(ocupacion.salida() != null)
                                            ${ocupacion.salida().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))}
                                        @else
                                            En curso
                                        @endif
                                    </td>
                                    <td>
                                        ${ocupacion.minutosUso() / 60} h
                                        ${ocupacion.minutosUso() % 60} min
                                    </td>
                                    <td>
                                        @if(ocupacion.activa())
                                            En curso
                                        @else
                                            Finalizada
                                        @endif
                                    </td>
                                </tr>
                            @endfor
                        </tbody>
                    </table>
                @endif
            </section>
        </section>
    `
)
