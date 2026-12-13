@param String title
@param String usuarioNombre
@param java.util.List<cl.ucn.app.model.Estudiante> estudiantes
@param java.util.List<cl.ucn.app.model.Asignatura> asignaturas
@param String mensaje = null
@param String error = null

@template.layout.main(
title = title,
usuarioNombre = usuarioNombre,
content = @`
    <link rel="stylesheet" href="/css/tutorias.css">
    <section class="tutorias">
        @template.tutorias.admin.menu(activo = "estudiantes")
        <h1>Estudiantes</h1>
        <p>Los estudiantes pueden reservar tutorías de las asignaturas que cursan.</p>
        @if(mensaje != null)
            <div class="tut-alerta-exito">${mensaje}</div>
        @endif
        @if(error != null)
            <div class="alert-error">${error}</div>
        @endif
        @if(estudiantes.isEmpty())
            <p class="tut-vacio">No hay estudiantes registrados.</p>
        @endif
        @for(var estudiante : estudiantes)
            <div class="info-card tut-sesion">
                <strong>${estudiante.getNombre()}</strong> · ${estudiante.getCorreo()}
                <p>
                    @if(estudiante.getAsignaturasCursadas().isEmpty())
                        Sin asignaturas asignadas.
                    @endif
                    @for(var ramo : estudiante.getAsignaturasCursadas())
                        <span class="tut-etiqueta">${ramo.getCodigo()} · ${ramo.getNombre()}</span>
                    @endfor
                </p>
                @if(!estudiante.estaRegistrado())
                    <p>Sin cuenta. Verifica la identidad del estudiante antes de entregarle el código de registro.</p>
                    <form method="post" action="/tutorias/admin/estudiantes/activacion">
                        <input type="hidden" name="correo" value="${estudiante.getCorreo()}">
                        <button type="submit" class="tut-btn">Generar código de registro</button>
                    </form>
                @elseif(asignaturas.size() > estudiante.getAsignaturasCursadas().size())
                    <details>
                        <summary>Agregar asignaturas</summary>
                        <form method="post" action="/tutorias/admin/estudiantes/${estudiante.getUsuario().getId()}/asignaturas">
                            @for(var ramo : asignaturas)
                                @if(!estudiante.cursaAsignatura(ramo.getId()))
                                    <label class="tut-opcion">
                                        <input type="checkbox" name="asignaturaIds" value="${ramo.getId()}">
                                        ${ramo.getCodigo()} · ${ramo.getNombre()}
                                    </label>
                                @endif
                            @endfor
                            <button type="submit" class="tut-btn">Guardar asignaturas</button>
                        </form>
                    </details>
                @endif
            </div>
        @endfor
    </section>
`
)
