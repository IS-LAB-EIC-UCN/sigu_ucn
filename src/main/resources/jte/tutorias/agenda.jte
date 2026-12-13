@import cl.ucn.app.model.EstadoInscripcion
@import cl.ucn.app.model.EstadoTutoria
@param String title
@param String usuarioNombre
@param String usuarioRol
@param boolean esTutor
@param boolean historial
@param java.time.LocalDateTime ahora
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
        @template.tutorias.menu(activo = historial ? "historial" : "agenda", usuarioRol = usuarioRol, esTutor = esTutor)
        <h1>${historial ? "Historial de tutorías" : "Mi agenda"}</h1>

        @if(mensaje != null)
            <div class="tut-alerta-exito">${mensaje}</div>
        @endif
        @if(error != null)
            <div class="alert-error">${error}</div>
        @endif

        <h2>Mis reservas</h2>
        @if(reservas.isEmpty())
            <div class="info-card">${historial ? "Aún no tienes reservas en el historial." : "No tienes reservas en tu agenda."}</div>
        @endif
        @for(var reserva : reservas)
            <div class="info-card tut-sesion">
                <strong>${reserva.asignaturaTexto()}</strong>
                <p>${reserva.tutoria().tutorNombre()} · ${reserva.tutoria().modalidadTexto()}</p>
                <p>${reserva.fechaTexto()} · ${reserva.horarioTexto()}</p>
                @if(reserva.estado() == EstadoInscripcion.CANCELADA)
                    <span class="tut-etiqueta tut-etiqueta-sin-cupos">${reserva.canceladaPorTutor() ? "Tutoría cancelada por el tutor" : "Reserva cancelada"}</span>
                    @if(reserva.motivo() != null)
                        <p>Motivo: ${reserva.motivo()}</p>
                    @endif
                @else
                    <span class="tut-etiqueta">${reserva.tutoria().cancelable(ahora) ? "Reservada" : reserva.tutoria().estadoAgenda(ahora)}</span>
                    @if(reserva.inscripcion().getAsistio() != null)
                        <p>Asistencia: ${reserva.inscripcion().getAsistio() ? "Presente" : "Ausente"}</p>
                    @endif
                    @if(reserva.tutoria().cancelable(ahora))
                        @template.tutorias.cancelar(accion = "/tutorias/inscripciones/" + reserva.id() + "/cancelar", sesion = false)
                    @endif
                @endif
            </div>
        @endfor

        @if(esTutor)
            <h2>${historial ? "Mis tutorías anteriores" : "Mis tutorías publicadas"}</h2>
            @if(tutorias.isEmpty())
                <div class="info-card">${historial ? "Aún no tienes tutorías en el historial." : "No tienes tutorías publicadas."}</div>
            @endif
            @for(var tutoria : tutorias)
                <div class="info-card tut-sesion">
                    <strong>${tutoria.asignaturaTexto()}</strong>
                    <p>${tutoria.fechaTexto()} · ${tutoria.horarioTexto()} · ${tutoria.modalidadTexto()}</p>
                    <span class="tut-etiqueta">${tutoria.estadoAgenda(ahora)}</span>
                    @if(tutoria.tutoria().getEstado() == EstadoTutoria.CANCELADA)
                        <p>Motivo: ${tutoria.tutoria().getMotivoCancelacion()}</p>
                    @elseif(tutoria.cancelable(ahora))
                        @template.tutorias.cancelar(accion = "/tutorias/" + tutoria.id() + "/cancelar", sesion = true)
                    @elseif(tutoria.finalizada(ahora) && !tutoria.finalizadaSinInscritos(ahora))
                        <a class="tut-btn" href="/tutorias/${tutoria.id()}/asistencia">${historial ? "Ver asistencia" : "Registrar asistencia"}</a>
                    @endif
                </div>
            @endfor
        @endif
    </section>
`
)
