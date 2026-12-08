@import cl.ucn.app.model.Usuario
@import java.util.List

@param String title
@param String usuarioNombre
@param boolean esAdmin
@param String flashOk
@param String flashError
@param List<Usuario> participantes
@param String nombre
@param String correo

@template.layout.main(
title = title,
usuarioNombre = usuarioNombre,
content = @`
    <section class="tl-page">
        <a class="tl-link" href="/talleres">← Volver a talleres</a>
        <div class="tl-header">
            <h1>Participantes</h1>
        </div>

        @template.talleres.flash(flashOk = flashOk, flashError = flashError)

        <div class="tl-card">
            <h2>Registrar participante</h2>
            <form class="tl-form" method="post" action="/participantes">
                <label>Nombre completo *
                    <input type="text" name="nombre" maxlength="100" value="${nombre}" required>
                </label>
                <label>Correo *
                    <input type="email" name="correo" maxlength="120" value="${correo}" required>
                </label>
                <label>Contraseña inicial * (mínimo 6 caracteres)
                    <input type="password" name="password" minlength="6" required>
                </label>
                <button class="tl-btn" type="submit">Registrar participante</button>
            </form>
        </div>

        <h2>Participantes registrados (${participantes.size()})</h2>
        @if(participantes.isEmpty())
            <p class="tl-vacio">Aún no hay participantes.</p>
        @else
            <table class="tl-tabla">
                <thead><tr><th>Nombre</th><th>Correo</th><th>Estado</th></tr></thead>
                <tbody>
                @for(Usuario u : participantes)
                    <tr>
                        <td>${u.getNombre()}</td>
                        <td>${u.getCorreo()}</td>
                        <td>
                            @if(Boolean.TRUE.equals(u.getActivo()))
                                <span class="tl-badge tl-badge-ok">Activo</span>
                            @else
                                <span class="tl-badge tl-badge-anulada">Inactivo</span>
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
