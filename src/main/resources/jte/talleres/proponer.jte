@param String title
@param String usuarioNombre
@param boolean esDocente = true
@param String flashOk
@param String flashError
@param String nombre
@param String categoria
@param String descripcion

@template.layout.main(
title = title,
usuarioNombre = usuarioNombre,
content = @`
    <section class="tl-page">
        <a class="tl-link" href="/docente/talleres">← Volver a mis talleres</a>
        <div class="tl-header">
            <h1>Proponer un taller como docente voluntario</h1>
        </div>

        @template.talleres.flash(flashOk = flashOk, flashError = flashError)

        <div class="tl-card">
            <p>Indica el nombre y la categoría del taller que te gustaría dictar. Un administrador revisará la propuesta, definirá la fecha, horario y sala, y decidirá si se publica.</p>
            <form class="tl-form" method="post" action="/docente/proponer">
                <label>Nombre del taller *
                    <input type="text" name="nombre" maxlength="120" value="${nombre}" placeholder="Ej. Introducción a Python" required>
                </label>

                <label>Categoría *
                    <input type="text" name="categoria" maxlength="50" value="${categoria}" placeholder="Ej. TECNOLOGIA, ARTE, DEPORTE" required>
                </label>

                <label>Descripción (opcional)
                    <textarea name="descripcion" rows="3" maxlength="500" placeholder="Breve descripción de los contenidos que propones">${descripcion}</textarea>
                </label>

                <div class="tl-actions">
                    <button class="tl-btn" type="submit">Enviar propuesta</button>
                    <a class="tl-btn tl-btn-secondary" href="/docente/talleres">Cancelar</a>
                </div>
            </form>
        </div>
    </section>
`
)
