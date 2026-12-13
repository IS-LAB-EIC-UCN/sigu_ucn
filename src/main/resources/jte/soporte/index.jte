@param String title
@param String usuarioNombre
@param String csrfToken
@param boolean esAdmin
@param boolean esTecnico

@template.layout.main(
    title = title,
    usuarioNombre = usuarioNombre,
    content = @`
        <section class="dashboard support-page">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <h1>Gestión de tickets de soporte</h1>
            <p>
                Registre y consulte sus solicitudes
                de soporte técnico universitario.
            </p>

            <div class="card-grid">
                @if(!esTecnico)
                <div class="info-card support-card">
                    <h3>Crear nuevo ticket</h3>

                    <form id="formTicket" method="post" action="/api/soporte/tickets">
                        <input type="hidden" name="csrfToken" value="${csrfToken}">

                        <div class="form-group">
                            <label for="titulo">Título</label>
                            <input type="text" id="titulo" name="titulo" maxlength="150" placeholder="Resumen del problema" required>
                        </div>

                        <div class="form-group">
                            <label for="descripcion">Descripción</label>
                            <textarea id="descripcion" name="descripcion" rows="5" required
                                      style="width:100%;
                                             padding:10px;
                                             border:1px solid #c9d2df;
                                             border-radius:8px;"
                                      placeholder="Describa el problema"
                            ></textarea>
                        </div>

                        <button type="submit" class="primary-btn" style="background:#1f3b73;color:white;"> Crear ticket</button>
                        <p id="mensajeTicket" role="status" aria-live="polite"></p>
                    </form>
                </div>
                @endif
                <div class="info-card support-card support-ticket-list">
                    <h3>Tickets registrados</h3>
                    <div class="support-filter-grid">
                        <label for="filtroEstado">Estado <select id="filtroEstado"><option value="">Todos</option><option>CREADO</option><option>ASIGNADO</option><option>EN_RESOLUCION</option><option>CERRADO</option></select></label>
                        <label for="filtroPrioridad">Prioridad <select id="filtroPrioridad"><option value="">Todas</option><option>BAJA</option><option>MEDIA</option><option>ALTA</option><option>URGENTE</option></select></label>
                        <label for="filtroTecnico">Técnico ID <input id="filtroTecnico" type="number" min="1"></label>
                        <button id="btnFiltrarTickets" type="button" class="primary-btn">Filtrar</button>
                    </div>
                    <p id="mensajeFiltros" role="status"></p>
                    <div id="listaTicketsFiltrados" aria-live="polite"></div>
                </div>
            </div>

            @if(esAdmin)
            <div class="info-card support-card support-section-card">
                <h2>Registrar usuario (HU06)</h2>
                <form id="formUsuario">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <label for="usuarioRut">RUT <input id="usuarioRut" name="rut" placeholder="12345678-9" required></label>
                    <label for="usuarioNombre">Nombre <input id="usuarioNombre" name="nombre" maxlength="100" required></label>
                    <label for="usuarioCorreo">Correo <input id="usuarioCorreo" name="correo" type="email" maxlength="120" required></label>
                    <label for="usuarioPassword">Contraseña <input id="usuarioPassword" name="password" type="password" maxlength="255" required></label>
                    <label for="usuarioRol">Rol <select id="usuarioRol" name="rol" required><option value="">Seleccione</option><option>ESTUDIANTE</option><option>DOCENTE</option><option>FUNCIONARIO</option><option>TECNICO</option><option>ADMIN</option></select></label>
                    <button type="submit" class="primary-btn">Registrar usuario</button>
                    <p id="mensajeUsuario" role="status" aria-live="polite"></p>
                </form>
            </div>
            @endif

            <div class="info-card support-card support-section-card">
                <h2>Comentarios del ticket (HU04)</h2>
                <p>Consulte y comente sus tickets propios o los que tenga asignados. Los tickets cerrados son de solo lectura.</p>
                <div class="form-group">
                    <label for="ticketComentario">Ticket</label>
                    <select id="ticketComentario" style="width:100%;padding:10px;">
                        <option value="">Cargando tickets...</option>
                    </select>
                </div>
                <div class="support-actions">
                    <button id="btnActualizarComentarios" type="button" class="primary-btn"
                            style="background:#1f3b73;color:white;">Actualizar comentarios</button>
                    <button id="btnVerHistorial" type="button" class="primary-btn" style="background:#1f3b73;color:white;">Ver historial del ticket</button>
                </div>
                <p id="estadoComentario"></p>
                <div id="listaComentarios" aria-live="polite" style="margin:16px 0;"></div>
                <div id="listaHistorial" aria-live="polite" style="margin:16px 0;"></div>
                <div class="form-group">
                    <label for="contenidoComentario">Nuevo comentario</label>
                    <textarea id="contenidoComentario" rows="4" maxlength="2000" disabled
                              style="width:100%;padding:10px;border:1px solid #c9d2df;border-radius:8px;"
                              placeholder="Escriba su comentario"></textarea>
                </div>
                <button id="btnAgregarComentario" type="button" class="primary-btn" disabled
                        style="background:#1f3b73;color:white;">Agregar comentario</button>
                <p id="mensajeComentario" role="status" aria-live="polite"></p>
            </div>

            @if(esAdmin)
                <div class="info-card" style="margin-top:24px;">
                    <h2>Asignar tickets a técnicos (HU02)</h2>
                    <p>
                        Solo se muestran tickets creados
                        pendientes de asignación.
                    </p>

                    <div class="form-group">
                        <label for="ticketPendiente">Ticket pendiente</label>

                        <select id="ticketPendiente" style="width:100%;padding:10px;">
                            <option value="">Cargando tickets...</option>
                        </select>
                    </div>

                    <div class="form-group">
                        <label for="tecnicoAsignacion"> Técnico de soporte </label>

                        <select id="tecnicoAsignacion" style="width:100%;padding:10px;">
                            <option value=""> Cargando técnicos...</option>
                        </select>
                    </div>

                    <button id="btnAsignarTicket"
                            type="button"
                            class="primary-btn"
                            style="background:#1f3b73;color:white;">
                        Asignar ticket
                    </button>

                    <p id="mensajeAsignacion" role="status" aria-live="polite"></p>
                </div>
            @endif

            @if(esTecnico)
                <div class="info-card" style="margin-top:24px;">
                    <h2>Clasificar ticket (HU07)</h2>
                    <p>Seleccione un ticket sin clasificar asignado a usted. La categoría solo puede definirse una vez.</p>

                    <div class="form-group">
                        <label for="ticketClasificacion">Ticket</label>
                        <select id="ticketClasificacion" style="width:100%;padding:10px;">
                            <option value="">Cargando tickets...</option>
                        </select>
                    </div>

                    <div class="form-group">
                        <label for="categoriaClasificacion">Categoría</label>
                        <select id="categoriaClasificacion" style="width:100%;padding:10px;">
                            <option value="">Cargando categorías...</option>
                        </select>
                    </div>

                    <button id="btnClasificarTicket" type="button" class="primary-btn"
                            style="background:#1f3b73;color:white;">Clasificar ticket</button>
                    <p id="mensajeClasificacion" role="status" aria-live="polite"></p>
                </div>

                <div class="info-card" style="margin-top:24px;">
                    <h2>Definir o modificar prioridad (HU08)</h2>
                    <p>Seleccione un ticket asignado a usted para definir o modificar su prioridad.</p>

                    <div class="form-group">
                        <label for="ticketPrioridad">Ticket</label>
                        <select id="ticketPrioridad" style="width:100%;padding:10px;">
                            <option value="">Cargando tickets...</option>
                        </select>
                    </div>

                    <p id="prioridadActual" aria-live="polite"></p>

                    <div class="form-group">
                        <label for="prioridadTicket">Prioridad</label>
                        <select id="prioridadTicket" style="width:100%;padding:10px;">
                            <option value="">Seleccione una prioridad</option>
                            <option value="BAJA">Baja</option>
                            <option value="MEDIA">Media</option>
                            <option value="ALTA">Alta</option>
                            <option value="URGENTE">Urgente</option>
                        </select>
                    </div>

                    <button id="btnDefinirPrioridad" type="button" class="primary-btn"
                            style="background:#1f3b73;color:white;">Guardar prioridad</button>
                    <p id="mensajePrioridad" role="status" aria-live="polite"></p>
                </div>

                <div class="info-card" style="margin-top:24px;">
                    <h2>Iniciar resolución (HU03)</h2>
                    <p>
                        Seleccione un ticket asignado a usted para indicar que está trabajando en él.
                    </p>

                    <div class="form-group">
                        <label for="ticketResolucion">Ticket asignado</label>
                        <select id="ticketResolucion" style="width:100%;padding:10px;">
                            <option value="">Cargando tickets...</option>
                        </select>
                    </div>

                    <button id="btnIniciarResolucion"
                            type="button"
                            class="primary-btn"
                            style="background:#1f3b73;color:white;">
                        Iniciar resolución
                    </button>

                    <p id="mensajeResolucion" role="status" aria-live="polite"></p>
                </div>

                <div class="info-card" style="margin-top:24px;">
                    <h2>Cerrar ticket (HU05)</h2>
                    <p>
                        Registre cómo se resolvió el problema para cerrar un ticket en resolución.
                    </p>

                    <div class="form-group">
                        <label for="ticketCierre">Ticket en resolución</label>
                        <select id="ticketCierre" style="width:100%;padding:10px;">
                            <option value="">Cargando tickets...</option>
                        </select>
                    </div>

                    <div class="form-group">
                        <label for="resolucionCierre">Resolución</label>
                        <textarea id="resolucionCierre" rows="4"
                                  style="width:100%;
                                         padding:10px;
                                         border:1px solid #c9d2df;
                                         border-radius:8px;"
                                  placeholder="Describa cómo se resolvió el problema"
                        ></textarea>
                    </div>

                    <button id="btnCerrarTicket"
                            type="button"
                            class="primary-btn"
                            style="background:#1f3b73;color:white;">
                        Cerrar ticket
                    </button>

                    <p id="mensajeCierre" role="status" aria-live="polite"></p>
                </div>
            @endif

        </section>

        <script src="/js/soporte/tickets.js" defer></script>
    `
)
