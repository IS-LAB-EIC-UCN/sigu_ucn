@import cl.ucn.app.dto.talleres.TallerResumen
@import cl.ucn.app.util.Formato
@import java.time.LocalDate
@import java.util.List

@param String title
@param String usuarioNombre
@param boolean esAdmin
@param boolean esDocente = false
@param boolean esEstudiante = false
@param String flashOk
@param String flashError
@param List<TallerResumen> talleres
@param List<String> categorias
@param String categoriaSeleccionada
@param String fechaSeleccionada
@param LocalDate hoy
@param int propuestasPendientes = 0

@template.layout.main(
title = title,
usuarioNombre = usuarioNombre,
content = @`
    <section class="tl-page">
        <div class="tl-header">
            <h1>Talleres disponibles</h1>
            <div class="tl-actions">
                @if(esEstudiante)
                    <a class="tl-btn tl-btn-secondary" href="/mis-inscripciones">Mis inscripciones</a>
                @endif
                @if(esDocente)
                    <a class="tl-btn tl-btn-secondary" href="/docente/talleres">Mis talleres asignados</a>
                    <a class="tl-btn" href="/docente/proponer">+ Proponer taller</a>
                @endif
                @if(esAdmin)
                    <a class="tl-btn tl-btn-secondary" href="/talleres/propuestas">
                        Propuestas @if(propuestasPendientes > 0)(${Formato.texto(propuestasPendientes)})@endif
                    </a>
                    <a class="tl-btn tl-btn-secondary" href="/participantes">Participantes</a>
                    <a class="tl-btn" href="/talleres/nuevo">+ Nuevo taller</a>
                @endif
            </div>
        </div>

        @template.talleres.flash(flashOk = flashOk, flashError = flashError)

        <form class="tl-filtros" method="get" action="/talleres">
            <label>Categoría
                <select name="categoria">
                    <option value="">Todas</option>
                    @for(String c : categorias)
                        <option value="${c}" selected="${c.equals(categoriaSeleccionada)}">${c}</option>
                    @endfor
                </select>
            </label>
            <label>Fecha
                <input type="date" name="fecha" value="${fechaSeleccionada}">
            </label>
            <button class="tl-btn" type="submit">Filtrar</button>
            <a class="tl-link" href="/talleres">Limpiar</a>
        </form>

        @if(talleres.isEmpty())
            <p class="tl-vacio">No hay talleres disponibles con esos filtros.</p>
        @else
            <table class="tl-tabla">
                <thead>
                <tr>
                    <th>Taller</th>
                    <th>Categoría</th>
                    <th>Fecha</th>
                    <th>Horario</th>
                    <th>Sala / Lugar</th>
                    <th>Docente</th>
                    <th>Cupos</th>
                    <th></th>
                </tr>
                </thead>
                <tbody>
                @for(TallerResumen t : talleres)
                    <tr>
                        <td><strong>${t.nombre()}</strong></td>
                        <td><span class="tl-tag">${t.categoria()}</span></td>
                        <td>${Formato.fecha(t.fecha())}</td>
                        <td>${Formato.hora(t.horaInicio())} – ${Formato.hora(t.horaFin())}</td>
                        <td>${Formato.texto(t.lugar())}</td>
                        <td>
                            @if(t.tieneDocente())
                                ${t.docenteNombre()}
                            @elseif(t.faltaDocenteUrgente(hoy))
                                <span class="tl-badge tl-badge-urgente">Sin docente (≤ 3 días)</span>
                            @else
                                <span class="tl-vacio">Sin asignar</span>
                            @endif
                        </td>
                        <td>
                            @if(t.esSinLimiteCupo())
                                <span class="tl-badge tl-badge-ok">Sin límite · ${Formato.texto(t.inscritos())} inscritos</span>
                            @elseif(t.estaLleno())
                                <span class="tl-badge tl-badge-lleno">Lleno · ${Formato.texto(t.enEspera())} en espera</span>
                            @else
                                <span class="tl-badge tl-badge-ok">${Formato.texto(t.cuposDisponibles())} / ${Formato.texto(t.cupoMaximo())}</span>
                            @endif
                        </td>
                        <td>
                            <a class="tl-link" href="/talleres/${Formato.texto(t.id())}">Ver detalle</a>
                            @if(esAdmin)
                                · <a class="tl-link" href="/talleres/${Formato.texto(t.id())}/editar">Editar</a>
                            @endif
                        </td>
                    </tr>
                @endfor
                </tbody>
            </table>
        @endif
    </section>
`
)
