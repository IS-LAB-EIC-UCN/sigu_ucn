@import java.util.Map

@param String title
@param String usuarioNombre
@param String rol
@param String flashOk = null
@param String flashError = null
@param Map<String, String> valores
@param String errorFormulario = null

@template.inventario.layout(
title = title, usuarioNombre = usuarioNombre, rol = rol,
flashOk = flashOk, flashError = flashError,
content = @`
    <h2>Registrar proveedor</h2>
    <p>Los campos con * son obligatorios. Puede usar un RUT u otro identificador comercial.</p>
    @if(errorFormulario != null)
        <div class="inv-alerta inv-alerta-error" role="alert">${errorFormulario}</div>
    @endif
    <form method="post" action="/inventario/proveedores/nuevo" class="inv-form">
        <div class="form-group">
            <label for="identificador">Identificador *</label>
            <input id="identificador" name="identificador" required maxlength="20" value="${valores.getOrDefault("identificador", "")}">
        </div>
        <div class="form-group">
            <label for="nombre">Nombre *</label>
            <input id="nombre" name="nombre" required maxlength="120" value="${valores.getOrDefault("nombre", "")}">
        </div>
        <div class="form-group">
            <label for="telefono">Teléfono</label>
            <input type="tel" id="telefono" name="telefono" maxlength="30" value="${valores.getOrDefault("telefono", "")}">
        </div>
        <div class="form-group">
            <label for="correo">Correo electrónico</label>
            <input type="email" id="correo" name="correo" maxlength="120" value="${valores.getOrDefault("correo", "")}">
        </div>
        <div class="form-group">
            <label for="direccion">Dirección</label>
            <input id="direccion" name="direccion" maxlength="200" value="${valores.getOrDefault("direccion", "")}">
        </div>
        <div class="inv-acciones">
            <button type="submit" class="inv-btn">Registrar proveedor</button>
            <a href="/inventario/proveedores" class="inv-btn inv-btn-secundario">Cancelar</a>
        </div>
    </form>
`
)
