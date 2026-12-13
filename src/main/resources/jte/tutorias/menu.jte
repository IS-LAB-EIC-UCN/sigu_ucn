@param String activo
@param String usuarioRol
@param boolean esTutor
@param boolean tienePerfil = true

<nav class="tut-subnav" aria-label="Navegación de tutorías">
    <a class="${"disponibles".equals(activo) ? "activo" : null}" href="/tutorias">Disponibles</a>
    @if("ADMIN".equals(usuarioRol))
        <a href="/tutorias/admin/asignaturas">Administración</a>
    @elseif(tienePerfil)
        <a class="${"agenda".equals(activo) ? "activo" : null}" href="/tutorias/agenda">Mi agenda</a>
        <a class="${"historial".equals(activo) ? "activo" : null}" href="/tutorias/historial">Historial</a>
    @endif
    @if(esTutor)
        <a class="${"publicar".equals(activo) ? "activo" : null}" href="/tutorias/publicar">Publicar tutoría</a>
    @endif
</nav>
