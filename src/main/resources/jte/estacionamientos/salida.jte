@import java.time.format.DateTimeFormatter
@import java.util.List
@import cl.ucn.app.service.SalidaEstacionamientoService
@import cl.ucn.app.service.SalidaEstacionamientoService.OcupacionActiva

@param String usuarioNombre
@param String mensaje
@param String error
@param String advertencia
@param String token
@param List<OcupacionActiva> ocupaciones

!{var formatoFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");}

@template.layout.main(
    title = "Registrar salida de estacionamiento",
    usuarioNombre = usuarioNombre,
    content = @`
        <section class="dashboard">

            <h1>Registrar salida (HU-07)</h1>

            <p>Registra la salida de un vehículo, libera su espacio y calcula el tiempo real de uso.</p>

            <p>
                <a href="/estacionamientos/ingreso">Ir a registrar ingreso</a>
                |
                <a href="/estacionamientos/vehiculos/nuevo">Volver a estacionamientos</a>
            </p>

            @if(!mensaje.isBlank())
                <div role="status"
                     style="background:#e6f5ec;
                            color:#22683e;
                            padding:12px;
                            border-radius:8px;
                            margin-bottom:16px;">
                    ${mensaje}
                </div>
            @endif

            @if(!advertencia.isBlank())
                <div role="alert"
                     style="background:#fff4e0;
                            color:#8a5300;
                            padding:12px;
                            border-radius:8px;
                            margin-bottom:16px;">
                    ${advertencia}
                </div>
            @endif

            @if(!error.isBlank())
                <div class="alert-error" role="alert">
                    ${error}
                </div>
            @endif

            <section class="info-card">

                <h2>Salida por patente</h2>

                <form method="post"
                      action="/estacionamientos/salida">

                    <input type="hidden" name="token" value="${token}">

                    <div class="form-group">
                        <label for="patente">Patente</label>

                        <input type="text"
                               id="patente"
                               name="patente"
                               placeholder="Ej. ABCD12"
                               maxlength="6"
                               required>
                    </div>

                    <button type="submit" class="primary-btn">
                        Registrar salida
                    </button>
                </form>
            </section>

            <section class="info-card" style="margin-top:24px;">

                <h2>Vehículos dentro del estacionamiento</h2>

                @if(ocupaciones.isEmpty())
                    <p>No hay vehículos con ingreso activo.</p>
                @else
                    <table style="width:100%; text-align:left; border-spacing:8px;">
                        <thead>
                            <tr>
                                <th scope="col">Patente</th>
                                <th scope="col">Espacio</th>
                                <th scope="col">Ingreso</th>
                                <th scope="col">Tiempo transcurrido</th>
                            </tr>
                        </thead>
                        <tbody>
                            @for(OcupacionActiva ocupacion : ocupaciones)
                                <tr>
                                    <th scope="row">${ocupacion.patente()}</th>
                                    <td>${ocupacion.codigoEstacionamiento()}</td>
                                    <td>${ocupacion.fechaHoraIngreso().format(formatoFecha)}</td>
                                    <td>${SalidaEstacionamientoService.formatearMinutos(ocupacion.minutosTranscurridos())}</td>
                                </tr>
                            @endfor
                        </tbody>
                    </table>
                @endif
            </section>
        </section>
    `
)
