@param String accion
@param boolean sesion

<details class="tut-cancelacion">
    <summary>${sesion ? "Cancelar tutoría" : "Cancelar reserva"}</summary>
    <form method="post" action="${accion}" class="tut-formulario">
        <div class="form-group">
            <label>
                ${sesion ? "Motivo de cancelación para los inscritos" : "Motivo de cancelación (opcional)"}
                <input type="text" name="motivo" maxlength="255" required="${sesion}">
            </label>
        </div>
        <button type="submit" class="tut-btn tut-btn-peligro">${sesion ? "Confirmar cancelación de la tutoría" : "Confirmar cancelación de mi reserva"}</button>
    </form>
</details>
