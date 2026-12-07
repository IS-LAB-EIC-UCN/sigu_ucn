
@param String usuarioNombre
@param String mensaje
@param String error
@param String token

@template.layout.main(
    title = "Registrar ingreso de estacionamiento",
    usuarioNombre = usuarioNombre,
    content = @`
        <section class="dashboard">

            <h1>Registrar ingreso (HU-06)</h1>

            <p>Registra la entrada física de un vehículo mediante su patente.</p>

            <p>
                <a href="/estacionamientos/vehiculos/nuevo">
                    Volver a estacionamientos
                </a>
                |
                <a href="/estacionamientos/salida">Registrar salida</a>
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

            @if(!error.isBlank())
                <div class="alert-error" role="alert">
                    ${error}
                </div>
            @endif

            <section class="info-card">

                <h2>Ingreso por patente</h2>

                <p>
                    Con una reserva aprobada vigente, el sistema asigna
                    el espacio de la reserva. Sin reserva, ingresa el ID
                    de una autorización registrada.
                </p>

                <form method="post"
                      action="/estacionamientos/ingreso">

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

                    <div class="form-group">
                        <label for="autorizacionId">
                            ID de autorización (solo ingreso excepcional)
                        </label>

                        <input type="number"
                               id="autorizacionId"
                               name="autorizacionId"
                               min="1"
                               step="1">
                    </div>

                    <button type="submit" class="primary-btn">
                        Registrar ingreso
                    </button>
                </form>
            </section>

            <section class="info-card" style="margin-top:24px;">

                <h2>Registrar autorización excepcional</h2>

                <p>
                    Solo para vehículos registrados sin reserva vigente
                    ni conflictos. La autorización vence en 30 minutos
                    y permite una única entrada.
                </p>

                <form method="post"
                      action="/estacionamientos/ingreso/autorizaciones">

                    <input type="hidden" name="token" value="${token}">

                    <div class="form-group">
                        <label for="patenteAutorizacion">Patente</label>

                        <input type="text"
                               id="patenteAutorizacion"
                               name="patente"
                               placeholder="Ej. ABCD12"
                               maxlength="6"
                               required>
                    </div>

                    <div class="form-group">
                        <label for="codigo">
                            Código del estacionamiento
                        </label>

                        <input type="text"
                               id="codigo"
                               name="codigo"
                               placeholder="Ej. C01"
                               maxlength="20"
                               required>
                    </div>

                    <div class="form-group">
                        <label for="motivo">
                            Motivo de la autorización
                        </label>

                        <input type="text"
                               id="motivo"
                               name="motivo"
                               maxlength="255"
                               required>
                    </div>

                    <button type="submit" class="primary-btn">
                        Registrar autorización
                    </button>
                </form>

            </section>
        </section>
    `
)
