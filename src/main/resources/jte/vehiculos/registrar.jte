@import java.util.List
@import cl.ucn.app.model.Vehiculo
@import cl.ucn.app.service.ReservaEstacionamientoService.ResumenReserva

@param String token
@param String title
@param String usuarioNombre
@param boolean mostrarAccesoAdmin
@param boolean mostrarAccesoIngreso
@param boolean mostrarAccesoHistorial
@param String patente
@param String error
@param String mensaje
@param List<Vehiculo> vehiculos
@param String reservaMensaje
@param String reservaError
@param List<ResumenReserva> reservas
@param String mensajeCancelacion
@param String errorCancelacion


@template.layout.main(
    title = title,
    usuarioNombre = usuarioNombre,
    content = @`
        <section class="dashboard gestion-vehiculos">

            <h1>Gestión de vehículos</h1>

            <p>
                Registra vehículos y consulta los que están
                asociados a tu cuenta universitaria.
            </p>

            @if(mostrarAccesoAdmin)
                <p><a href="/estacionamientos/admin">Administrar espacios de estacionamiento</a></p>
            @endif

            @if(mostrarAccesoIngreso)
                <p>
                    <a href="/estacionamientos/ingreso">
                        Registrar ingreso de vehículos
                    </a>
                </p>
            @endif

            @if(mostrarAccesoHistorial)
                <p>
                    <a href="/estacionamientos/historial">
                        Consultar historial de estacionamientos
                    </a>
                </p>
            @endif

            <div class="vehiculos-grid">

                <div class="info-card">

                    <h2>Registrar vehículo (HU-01)</h2>

                    <p>Ingresa la patente del vehículo que deseas asociar a tu cuenta.</p>

                    @if(mensaje != null && !mensaje.isBlank())
                        <div role="status"
                             style="background:#e6f5ec;
                                    color:#22683e;
                                    padding:12px;
                                    border-radius:8px;
                                    margin-bottom:16px;">
                            ${mensaje}
                        </div>
                    @endif

                    @if(error != null && !error.isBlank())
                        <div class="alert-error" role="alert">
                            ${error}
                        </div>
                    @endif

                    <form method="post"
                          action="/estacionamientos/vehiculos">
                        <input type="hidden" name="token" value="${token}">

                        <div class="form-group">
                            <label for="patente">
                                Patente del vehículo
                            </label>

                            <input
                                type="text"
                                id="patente"
                                name="patente"
                                value="${patente}"
                                placeholder="Ej: ABCD12"
                                maxlength="6"
                                required>
                        </div>

                        <button type="submit"
                                class="primary-btn"
                                style="background:#1f3b73; color:white;">
                            Registrar vehículo
                        </button>

                    </form>

                </div>

                <div class="info-card">

                    <h2>Mis vehículos</h2>

                    <p>
                        Vehículos registrados en tu cuenta.
                    </p>

                    <div style="
                        background:#eef2f8;
                        padding:12px;
                        border-radius:8px;
                        margin-bottom:16px;
                    ">
                        <strong>Total de vehículos:</strong>
                        ${vehiculos.size()}
                    </div>

                    @if(vehiculos.isEmpty())

                        <div style="
                            text-align:center;
                            padding:24px;
                            color:#666;
                        ">
                            <p>No tienes vehículos registrados todavía.</p>
                            <p>Utiliza el formulario para agregar tu primer vehículo.</p>
                        </div>

                    @else

                        @for(Vehiculo vehiculo : vehiculos)

                            <div style="
                                border:1px solid #ddd;
                                border-radius:8px;
                                padding:16px;
                                margin-bottom:12px;
                            ">

                                <div style="
                                    display:flex;
                                    justify-content:space-between;
                                    align-items:center;
                                    gap:12px;
                                ">
                                    <div>
                                        <strong>Vehículo</strong>
                                        <h3 style="margin:6px 0;">
                                            ${vehiculo.getPatente()}
                                        </h3>
                                        <small style="color:#666;">
                                            Asociado a tu cuenta
                                        </small>
                                    </div>

                                    <span style="font-size:28px;">
                                        🚗
                                    </span>
                                </div>

                            </div>

                        @endfor

                    @endif

                </div>

            </div>


            <section class="info-card reserva-panel" id="reservar-estacionamiento">

                <h2>Reservar estacionamiento</h2>

                @if(reservaMensaje != null && !reservaMensaje.isBlank())
                    <div role="status"
                        style="background:#e6f5ec; color:#22683e; padding:12px; border-radius:8px; margin-bottom:16px;">
                        ${reservaMensaje}
                    </div>
                @endif

                @if(reservaError != null && !reservaError.isBlank())
                    <div class="alert-error" role="alert">
                        ${reservaError}
                    </div>
                @endif

                @if(vehiculos.isEmpty())
                    <p>Primero debes registrar un vehículo para poder reservar.</p>
                @else

                    <p>La disponibilidad corresponde al intervalo solicitado. Para ingresar, el espacio debe estar físicamente libre.</p>
                    <form id="formulario-reserva" method="post" action="/estacionamientos/reservar"
                          data-disponibilidad="/estacionamientos/disponibilidad">
                        <input type="hidden" name="token" value="${token}">

                        <div class="form-group">
                            <label for="vehiculoId">Mi vehículo</label>
                            <select id="vehiculoId" name="vehiculoId" required>
                                <option value="">Selecciona tu vehículo</option>
                                @for(Vehiculo vehiculo : vehiculos)
                                    <option value="${vehiculo.getId()}">
                                        ${vehiculo.getPatente()}
                                    </option>
                                @endfor
                            </select>
                        </div>

                        <div class="reserva-fechas">
                            <div class="form-group">
                                <label for="fechaHoraInicio">Fecha y hora de inicio</label>
                                <input type="datetime-local" id="fechaHoraInicio" name="fechaHoraInicio" required>
                            </div>
                            <div class="form-group">
                                <label for="fechaHoraFin">Fecha y hora de término</label>
                                <input type="datetime-local" id="fechaHoraFin" name="fechaHoraFin" required>
                            </div>
                        </div>

                        <fieldset class="reserva-espacios">
                            <legend>Estacionamientos disponibles <span id="reserva-cantidad"></span></legend>
                            <p id="reserva-estado" role="status" aria-live="polite">Selecciona tu vehículo e ingresa el inicio y el término.</p>
                            <div class="reserva-grid" id="reserva-resultados"></div>
                            <p class="reserva-seleccion" id="reserva-seleccion" role="status" aria-live="polite"></p>
                        </fieldset>

                        <button type="submit" class="primary-btn" disabled>
                            Confirmar reserva
                        </button>

                    </form>
                    <script src="/js/disponibilidad-estacionamientos.js" defer></script>
                @endif

            </section>

            <section id="mis-reservas" class="info-card" style="margin-top:24px; overflow-x:auto;">
                <h2>Mis reservas</h2>
                @template.estacionamientos.reservas-listado(
                    token = token,
                    reservas = reservas,
                    mostrarPropietario = false,
                    rutaCancelacion = "/estacionamientos/reservas",
                    mensajeCancelacion = mensajeCancelacion,
                    errorCancelacion = errorCancelacion
                )
            </section>
        </section>
    `
)
