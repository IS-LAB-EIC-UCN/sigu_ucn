@import cl.ucn.app.model.Usuario
@import cl.ucn.app.model.talleres.SalaTaller
@import cl.ucn.app.util.Formato
@import java.util.List

@param String title
@param String usuarioNombre
@param boolean esAdmin
@param String flashOk
@param String flashError
@param String modo = "nuevo"
@param String accionFormulario = "/talleres"
@param String nombre
@param String categoria
@param String descripcion
@param String fecha
@param String horaInicio
@param String horaFin
@param String lugar
@param String cupoMaximo
@param String salaId = ""
@param String docenteId = ""
@param List<SalaTaller> salas
@param List<Usuario> docentes

@template.layout.main(
title = title,
usuarioNombre = usuarioNombre,
content = @`
    <section class="tl-page">
        @if("revisar".equals(modo))
            <a class="tl-link" href="/talleres/propuestas">← Volver a propuestas</a>
        @else
            <a class="tl-link" href="/talleres">← Volver a talleres</a>
        @endif

        <div class="tl-header">
            @if("editar".equals(modo))
                <h1>Editar taller</h1>
            @elseif("revisar".equals(modo))
                <h1>Revisar y aprobar propuesta</h1>
            @else
                <h1>Registrar nuevo taller</h1>
            @endif
        </div>

        @template.talleres.flash(flashOk = flashOk, flashError = flashError)

        <div class="tl-card">
            <form class="tl-form" method="post" action="${accionFormulario}">
                <label>Nombre del taller *
                    <input type="text" name="nombre" maxlength="120" value="${nombre}" placeholder="Ej. Introducción a Python" required>
                </label>

                <div class="tl-fila">
                    <label>Categoría *
                        <input type="text" name="categoria" maxlength="50" value="${categoria}" placeholder="Ej. TECNOLOGIA, ARTE, DEPORTE" required>
                    </label>
                    <label>Docente asignado
                        <select name="docenteId">
                            <option value="">Sin asignar (solo si faltan más de 3 días)</option>
                            @for(Usuario d : docentes)
                                <option value="${Formato.texto(d.getId())}" selected="${Formato.texto(d.getId()).equals(docenteId)}">
                                    ${d.getNombre()} (${d.getCorreo()})
                                </option>
                            @endfor
                        </select>
                    </label>
                </div>

                <div class="tl-fila">
                    <label>Sala *
                        <select name="salaId" id="tl-sala-select" required>
                            <option value="">-- Seleccionar sala --</option>
                            @for(SalaTaller s : salas)
                                <option value="${Formato.texto(s.getId())}"
                                        data-min="${s.getCupoMinimo() == null ? "" : Formato.texto(s.getCupoMinimo())}"
                                        data-max="${s.getCupoMaximo() == null ? "" : Formato.texto(s.getCupoMaximo())}"
                                        data-abierto="${s.esSinLimite() ? "true" : "false"}"
                                        selected="${Formato.texto(s.getId()).equals(salaId)}">
                                    ${s.getPabellon()} · ${s.etiquetaCompleta()}
                                </option>
                            @endfor
                        </select>
                    </label>
                    <label>Cupo máximo (según sala)
                        <input type="number" name="cupoMaximo" id="tl-cupo-input" min="1" value="${cupoMaximo}" placeholder="Seleccione una sala">
                        <small id="tl-cupo-ayuda" class="tl-ayuda">El cupo depende de la capacidad de la sala seleccionada.</small>
                    </label>
                </div>

                <div class="tl-fila">
                    <label>Fecha *
                        <input type="date" name="fecha" value="${fecha}" required>
                    </label>
                    <label>Hora inicio *
                        <input type="time" name="horaInicio" value="${horaInicio}" required>
                    </label>
                    <label>Hora término *
                        <input type="time" name="horaFin" value="${horaFin}" required>
                    </label>
                </div>

                <label id="tl-lugar-label">Detalle de ubicación (opcional, ej. aire libre, cancha, biblioteca)
                    <input type="text" name="lugar" maxlength="100" value="${lugar}" placeholder="Ej. Zona de fútbol, Biblioteca, Aire libre">
                </label>

                <label>Descripción
                    <textarea name="descripcion" rows="3" maxlength="500" placeholder="Breve descripción de los contenidos del taller">${descripcion}</textarea>
                </label>

                <div class="tl-actions">
                    @if("editar".equals(modo))
                        <button class="tl-btn" type="submit">Guardar cambios</button>
                    @elseif("revisar".equals(modo))
                        <button class="tl-btn" type="submit">Aprobar y publicar taller</button>
                    @else
                        <button class="tl-btn" type="submit">Guardar taller</button>
                    @endif
                    <a class="tl-btn tl-btn-secondary" href="/talleres">Cancelar</a>
                </div>
            </form>
        </div>

        <script>
            (function () {
                var select = document.getElementById('tl-sala-select');
                var cupoInput = document.getElementById('tl-cupo-input');
                var ayuda = document.getElementById('tl-cupo-ayuda');
                var lugarLabel = document.getElementById('tl-lugar-label');

                function actualizarCupo() {
                    var opt = select.options[select.selectedIndex];
                    if (!opt || !opt.value) {
                        cupoInput.value = '';
                        cupoInput.disabled = true;
                        cupoInput.required = false;
                        ayuda.textContent = 'Seleccione una sala para definir la capacidad.';
                        lugarLabel.style.display = 'none';
                        return;
                    }
                    var min = opt.getAttribute('data-min');
                    var max = opt.getAttribute('data-max');
                    var abierto = opt.getAttribute('data-abierto') === 'true';

                    if (abierto) {
                        cupoInput.value = '';
                        cupoInput.disabled = true;
                        cupoInput.readOnly = false;
                        cupoInput.required = false;
                        cupoInput.placeholder = 'Sin límite';
                        ayuda.textContent = 'Espacio abierto: sin límite de cupos.';
                        lugarLabel.style.display = 'flex';
                    } else if (min === max) {
                        cupoInput.disabled = false;
                        cupoInput.readOnly = true;
                        cupoInput.required = true;
                        cupoInput.min = min;
                        cupoInput.max = max;
                        cupoInput.value = max;
                        ayuda.textContent = 'Capacidad fija de la sala: ' + max + ' estudiantes.';
                        lugarLabel.style.display = 'none';
                    } else {
                        cupoInput.disabled = false;
                        cupoInput.readOnly = false;
                        cupoInput.required = true;
                        cupoInput.min = min;
                        cupoInput.max = max;
                        var actual = parseInt(cupoInput.value, 10);
                        if (isNaN(actual) || actual < parseInt(min, 10) || actual > parseInt(max, 10)) {
                            cupoInput.value = max;
                        }
                        ayuda.textContent = 'Capacidad variable: elija entre ' + min + ' y ' + max + ' estudiantes.';
                        lugarLabel.style.display = 'none';
                    }
                }

                select.addEventListener('change', actualizarCupo);
                actualizarCupo();
            })();
        </script>
    </section>
`
)
