@param String title
@param String usuarioNombre
@param String usuarioRol = null
@param boolean esTutor
@param java.util.List<cl.ucn.app.dto.ReservaAgenda> reservas
@param java.util.List<cl.ucn.app.dto.TutoriaDetalle> tutorias
@param String mensaje = null
@param String error = null

@template.layout.main(
title = title,
usuarioNombre = usuarioNombre,
usuarioRol = usuarioRol,
esTutor = esTutor,
content = @`
    <link rel="stylesheet" href="/css/tutorias.css">
    <section class="tutorias">
        <div class="tut-encabezado">
            <h1>Mi agenda</h1>
        </div>

        <nav class="tut-subnav" aria-label="Navegación de tutorías">
            <a class="tut-btn tut-btn-secundario" href="/tutorias">Disponibles</a>
            @if("ADMIN".equals(usuarioRol))
                <a class="tut-btn tut-btn-secundario" href="/tutorias/admin/asignaturas">Administración</a>
            @else
                <a class="tut-btn tut-btn-secundario activo" href="/tutorias/agenda">Mi agenda</a>
            @endif
            @if(esTutor)
                <a class="tut-btn tut-btn-secundario" href="/tutorias/publicar">Publicar tutoría</a>
            @endif
        </nav>

        @if(mensaje != null)
            <div class="tut-alerta-exito">${mensaje}</div>
        @endif
        @if(error != null)
            <div class="alert-error">${error}</div>
        @endif

        <h2>Mis reservas</h2>
        @if(reservas.isEmpty())
            <div class="info-card">No tienes reservas registradas.</div>
        @else
            @for(var reserva : reservas)
                <div class="info-card">
                    <strong>${reserva.asignaturaTexto()}</strong>
                    <p>${reserva.fechaTexto()}</p>
                    <p>${reserva.horarioTexto()}</p>
                    <p>Estado: ${reserva.estado()}</p>
                    @if(reserva.estado() == cl.ucn.app.model.EstadoInscripcion.RESERVADA)
                        <form method="post" action="/tutorias/inscripciones/${reserva.id()}/cancelar"
                              onsubmit="return confirm('¿Deseas cancelar esta reserva?')">
                            <button type="submit" class="tut-btn tut-btn-peligro">Cancelar reserva</button>
                        </form>
                    @endif
                </div>
            @endfor
        @endif

        @if(esTutor)
            <h2>Mis tutorías publicadas</h2>
            @if(tutorias.isEmpty())
                <div class="info-card">No tienes tutorías publicadas.</div>
            @else
                @for(var tutoria : tutorias)
                    <div class="info-card">
                        <strong>${tutoria.asignaturaTexto()}</strong>
                        <p>${tutoria.fechaTexto()}</p>
                        <p>${tutoria.horarioTexto()}</p>
                        <p>Estado: ${tutoria.estadoTexto()}</p>
                    </div>
                @endfor
            @endif
        @endif
    </section>
`
)
