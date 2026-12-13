@param String title
@param String usuarioNombre
@param String usuarioRol
@param boolean esTutor
@param Long tutoriaId
@param cl.ucn.app.dto.NominaTutoria nomina
@param String error = null

@template.layout.main(
title = title,
usuarioNombre = usuarioNombre,
usuarioRol = usuarioRol,
esTutor = esTutor,
content = @`
    <link rel="stylesheet" href="/css/tutorias.css">
    <section class="tutorias">
        @template.tutorias.menu(activo = nomina.realizada() ? "historial" : "agenda", usuarioRol = usuarioRol, esTutor = esTutor)
        <h1>${nomina.realizada() ? "Asistencia registrada" : "Registrar asistencia"}</h1>
        <h2>${nomina.asignatura()}</h2>
        <p>${nomina.fecha()} · ${nomina.horario()}</p>
        @if(error != null)
            <div class="alert-error">${error}</div>
        @endif
        <div class="info-card">
            @if(nomina.inscritos().isEmpty())
                <p class="tut-vacio">No hay estudiantes inscritos en esta tutoría.</p>
            @else
                <form method="post" action="/tutorias/${tutoriaId}/asistencia">
                    @for(var inscrito : nomina.inscritos())
                        @if(nomina.realizada())
                            <p><strong>${inscrito.getEstudiante().getNombre()}</strong> · ${inscrito.getAsistio() ? "Presente" : "Ausente"}</p>
                        @else
                            <fieldset class="tut-fieldset">
                                <legend>${inscrito.getEstudiante().getNombre()} · ${inscrito.getEstudiante().getCorreo()}</legend>
                                <label><input type="radio" name="asistencia_${inscrito.getId()}" value="presente" required> Presente</label>
                                <label><input type="radio" name="asistencia_${inscrito.getId()}" value="ausente" required> Ausente</label>
                            </fieldset>
                        @endif
                    @endfor
                    @if(!nomina.realizada())
                        <p>Una vez guardada la asistencia, la tutoría quedará realizada y no podrás modificar la lista.</p>
                        <button type="submit" class="tut-btn">Guardar asistencia</button>
                    @endif
                </form>
            @endif
        </div>
    </section>
`
)
