@import cl.ucn.app.dto.talleres.TallerResumen
@import cl.ucn.app.model.talleres.Taller
@import cl.ucn.app.util.Formato
@import java.util.List

@param String title
@param String usuarioNombre
@param boolean esDocente = true
@param String flashOk
@param String flashError
@param List<TallerResumen> talleresAsignados
@param List<Taller> misPropuestas

@template.layout.main(
title = title,
usuarioNombre = usuarioNombre,
content = @`
    <section class="tl-page">
        <a class="tl-link" href="/talleres">← Volver a talleres</a>
        <div class="tl-header">
            <h1>Mis talleres asignados</h1>
            <div class="tl-actions">
                <a class="tl-btn" href="/docente/proponer">+ Proponer taller</a>
            </div>
        </div>

        @template.talleres.flash(flashOk = flashOk, flashError = flashError)

        <h2>Talleres asignados (${Formato.texto(talleresAsignados.size())})</h2>
        @if(talleresAsignados.isEmpty())
            <p class="tl-vacio">Aún no tienes talleres asignados.</p>
        @else
            <table class="tl-tabla">
                <thead>
                <tr>
                    <th>Taller</th>
                    <th>Categoría</th>
                    <th>Fecha</th>
                    <th>Horario</th>
                    <th>Sala / Lugar</th>
                    <th>Inscritos</th>
                    <th></th>
                </tr>
                </thead>
                <tbody>
                @for(TallerResumen t : talleresAsignados)
                    <tr>
                        <td><strong>${t.nombre()}</strong></td>
                        <td><span class="tl-tag">${t.categoria()}</span></td>
                        <td>${Formato.fecha(t.fecha())}</td>
                        <td>${Formato.hora(t.horaInicio())} – ${Formato.hora(t.horaFin())}</td>
                        <td>${Formato.texto(t.lugar())}</td>
                        <td>
                            @if(t.esSinLimiteCupo())
                                ${Formato.texto(t.inscritos())} (Sin límite)
                            @else
                                ${Formato.texto(t.inscritos())} / ${Formato.texto(t.cupoMaximo())}
                                @if(t.enEspera() > 0)
                                    · ${Formato.texto(t.enEspera())} en espera
                                @endif
                            @endif
                        </td>
                        <td><a class="tl-link" href="/talleres/${Formato.texto(t.id())}">Ver estudiantes</a></td>
                    </tr>
                @endfor
                </tbody>
            </table>
        @endif

        <h2>Mis propuestas pendientes (${Formato.texto(misPropuestas.size())})</h2>
        @if(misPropuestas.isEmpty())
            <p class="tl-vacio">No tienes propuestas pendientes de aprobación.</p>
        @else
            <table class="tl-tabla">
                <thead>
                <tr>
                    <th>Taller propuesto</th>
                    <th>Categoría</th>
                    <th>Descripción</th>
                    <th>Estado</th>
                </tr>
                </thead>
                <tbody>
                @for(Taller p : misPropuestas)
                    <tr>
                        <td><strong>${p.getNombre()}</strong></td>
                        <td><span class="tl-tag">${p.getCategoria()}</span></td>
                        <td>${p.getDescripcion() == null ? "—" : p.getDescripcion()}</td>
                        <td><span class="tl-badge tl-badge-espera">Pendiente de aprobación</span></td>
                    </tr>
                @endfor
                </tbody>
            </table>
        @endif
    </section>
`
)
