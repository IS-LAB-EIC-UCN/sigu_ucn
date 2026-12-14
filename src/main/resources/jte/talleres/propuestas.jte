@import cl.ucn.app.model.talleres.Taller
@import cl.ucn.app.util.Formato
@import java.util.List

@param String title
@param String usuarioNombre
@param boolean esAdmin
@param String flashOk
@param String flashError
@param List<Taller> propuestas

@template.layout.main(
title = title,
usuarioNombre = usuarioNombre,
content = @`
    <section class="tl-page">
        <a class="tl-link" href="/talleres">← Volver a talleres</a>
        <div class="tl-header">
            <h1>Propuestas de docentes</h1>
        </div>

        @template.talleres.flash(flashOk = flashOk, flashError = flashError)

        @if(propuestas.isEmpty())
            <p class="tl-vacio">No hay propuestas pendientes de revisión.</p>
        @else
            <table class="tl-tabla">
                <thead>
                <tr>
                    <th>Taller propuesto</th>
                    <th>Categoría</th>
                    <th>Docente voluntario</th>
                    <th>Descripción</th>
                    <th>Acciones</th>
                </tr>
                </thead>
                <tbody>
                @for(Taller p : propuestas)
                    <tr>
                        <td><strong>${p.getNombre()}</strong></td>
                        <td><span class="tl-tag">${p.getCategoria()}</span></td>
                        <td>${p.getDocente() == null ? "—" : p.getDocente().getNombre()}</td>
                        <td>${p.getDescripcion() == null ? "—" : p.getDescripcion()}</td>
                        <td>
                            <div class="tl-actions">
                                <a class="tl-btn" href="/talleres/${Formato.texto(p.getId())}/revisar">Revisar y aprobar</a>
                                <form method="post" action="/talleres/${Formato.texto(p.getId())}/rechazar">
                                    <button class="tl-btn-mini" type="submit">Rechazar</button>
                                </form>
                            </div>
                        </td>
                    </tr>
                @endfor
                </tbody>
            </table>
        @endif
    </section>
`
)
