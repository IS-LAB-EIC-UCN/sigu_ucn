@import cl.ucn.app.dto.talleres.ListadoInscritos
@import cl.ucn.app.dto.talleres.TallerResumen
@import cl.ucn.app.model.talleres.Inscripcion
@import cl.ucn.app.util.Formato
@import java.time.LocalDate

@param String title
@param String usuarioNombre
@param boolean esAdmin
@param boolean esDocente = false
@param boolean esEstudiante = false
@param String flashOk
@param String flashError
@param TallerResumen taller
@param LocalDate hoy
@param ListadoInscritos listado = null
@param boolean puedeAnularInscritos = false

@template.layout.main(
title = title,
usuarioNombre = usuarioNombre,
content = @`
    <section class="tl-page">
        <a class="tl-link" href="/talleres">← Volver a talleres</a>
        <div class="tl-header">
            <div>
                <h1>${taller.nombre()}</h1>
                <span class="tl-tag">${taller.categoria()}</span>
                @if(taller.estaCancelado())
                    <span class="tl-badge tl-badge-urgente">Cancelado</span>
                @endif
            </div>
            @if(esAdmin && !taller.estaCancelado())
                <div class="tl-actions">
                    <a class="tl-btn tl-btn-secondary" href="/talleres/${Formato.texto(taller.id())}/editar">Editar taller</a>
                    <form method="post" action="/talleres/${Formato.texto(taller.id())}/cancelar"
                          onsubmit="return confirm('¿Seguro que deseas cancelar este taller? Dejará de estar disponible para inscripciones.');">
                        <button class="tl-btn-mini" type="submit">Cancelar taller</button>
                    </form>
                </div>
            @endif
        </div>

        @template.talleres.flash(flashOk = flashOk, flashError = flashError)

        @if(esAdmin && taller.faltaDocenteUrgente(hoy))
            <div class="tl-alert tl-alert-error">
                Atención: faltan 3 días o menos para este taller y aún no tiene docente asignado.
                <a class="tl-link" href="/talleres/${Formato.texto(taller.id())}/editar">Asignar docente ahora</a>
            </div>
        @endif

        <div class="tl-card">
            <dl class="tl-datos">
                <dt>Fecha</dt><dd>${Formato.fecha(taller.fecha())}</dd>
                <dt>Horario</dt><dd>${Formato.hora(taller.horaInicio())} – ${Formato.hora(taller.horaFin())}</dd>
                <dt>Sala / Lugar</dt><dd>${Formato.texto(taller.lugar())}</dd>
                <dt>Docente</dt>
                <dd>
                    @if(taller.tieneDocente())
                        ${taller.docenteNombre()}
                    @else
                        <span class="tl-vacio">Sin docente asignado</span>
                    @endif
                </dd>
                <dt>Cupo máximo</dt>
                <dd>
                    @if(taller.esSinLimiteCupo())
                        Sin límite
                    @else
                        ${Formato.texto(taller.cupoMaximo())}
                    @endif
                </dd>
                <dt>Inscritos</dt><dd>${Formato.texto(taller.inscritos())}</dd>
                @if(!taller.esSinLimiteCupo())
                    <dt>En lista de espera</dt><dd>${Formato.texto(taller.enEspera())}</dd>
                @endif
            </dl>

            @if(taller.estaCancelado())
                <p class="tl-aviso">Este taller fue cancelado y ya no acepta inscripciones.</p>
            @elseif(esEstudiante)
                <form method="post" action="/talleres/${Formato.texto(taller.id())}/inscribir">
                    @if(taller.estaLleno())
                        <p class="tl-aviso">El taller está lleno. Si te inscribes, quedarás en la lista de espera y entrarás automáticamente cuando se libere un cupo.</p>
                        <button class="tl-btn tl-btn-secondary" type="submit">Unirme a la lista de espera</button>
                    @else
                        <button class="tl-btn" type="submit">Inscribirme</button>
                    @endif
                </form>
            @else
                <p class="tl-vacio">Solo los estudiantes pueden inscribirse en talleres.</p>
            @endif
        </div>

        @if(listado != null)
            <h2>Participantes inscritos (${Formato.texto(listado.inscritos().size())})</h2>
            @if(listado.inscritos().isEmpty())
                <p class="tl-vacio">No hay participantes inscritos todavía.</p>
            @else
                <table class="tl-tabla">
                    <thead>
                    <tr>
                        <th>#</th>
                        <th>Nombre</th>
                        <th>Correo</th>
                        <th>Fecha de inscripción</th>
                        @if(puedeAnularInscritos)
                            <th>Acción</th>
                        @endif
                    </tr>
                    </thead>
                    <tbody>
                    @for(Inscripcion ins : listado.inscritos())
                        <tr>
                            <td>${Formato.texto(listado.inscritos().indexOf(ins) + 1)}</td>
                            <td>${ins.getUsuario().getNombre()}</td>
                            <td>${ins.getUsuario().getCorreo()}</td>
                            <td>${Formato.fechaHora(ins.getFechaInscripcion())}</td>
                            @if(puedeAnularInscritos)
                                <td>
                                    <form method="post" action="/inscripciones/${Formato.texto(ins.getId())}/anular">
                                        <input type="hidden" name="volver" value="/talleres/${Formato.texto(taller.id())}">
                                        <button class="tl-btn-mini" type="submit">Anular</button>
                                    </form>
                                </td>
                            @endif
                        </tr>
                    @endfor
                    </tbody>
                </table>
            @endif

            @if(!taller.esSinLimiteCupo())
                <h2>Lista de espera (${Formato.texto(listado.listaEspera().size())})</h2>
                @if(listado.listaEspera().isEmpty())
                    <p class="tl-vacio">No hay participantes en lista de espera.</p>
                @else
                    <table class="tl-tabla">
                        <thead>
                        <tr>
                            <th>Posición</th>
                            <th>Nombre</th>
                            <th>Correo</th>
                            <th>Fecha de solicitud</th>
                            @if(puedeAnularInscritos)
                                <th>Acción</th>
                            @endif
                        </tr>
                        </thead>
                        <tbody>
                        @for(Inscripcion esp : listado.listaEspera())
                            <tr>
                                <td>${Formato.texto(listado.listaEspera().indexOf(esp) + 1)}</td>
                                <td>${esp.getUsuario().getNombre()}</td>
                                <td>${esp.getUsuario().getCorreo()}</td>
                                <td>${Formato.fechaHora(esp.getFechaInscripcion())}</td>
                                @if(puedeAnularInscritos)
                                    <td>
                                        <form method="post" action="/inscripciones/${Formato.texto(esp.getId())}/anular">
                                            <input type="hidden" name="volver" value="/talleres/${Formato.texto(taller.id())}">
                                            <button class="tl-btn-mini" type="submit">Anular</button>
                                        </form>
                                    </td>
                                @endif
                            </tr>
                        @endfor
                        </tbody>
                    </table>
                @endif
            @endif
        @endif
    </section>
`
)
