@param String title
@param String usuarioNombre
@param String usuarioRol = null
@param boolean esTutor = false
@param String mensaje
@param String encabezado = "No es posible completar la operación"

@template.layout.main(
title = title,
usuarioNombre = usuarioNombre,
usuarioRol = usuarioRol,
esTutor = esTutor,
content = @`
    <link rel="stylesheet" href="/css/tutorias.css">
    <section class="tutorias">
        <div class="info-card">
            <h1>${encabezado}</h1>
            <div class="alert-error">${mensaje}</div>
            <a class="tut-btn tut-btn-secundario" href="/home">Volver al inicio</a>
        </div>
    </section>
`
)
