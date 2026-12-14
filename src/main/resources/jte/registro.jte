@param cl.ucn.app.dto.RegistroForm form
@param String error
@param String campoError
@param String codigo = ""

<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Registro - SIGU-UCN</title>
    <link rel="stylesheet" href="/css/styles.css">
</head>
<body class="login-body">
    <main class="login-card">
        <h1>SIGU-UCN</h1>
        <h2>Registro de estudiante</h2>
        @if(error != null)
            <div class="alert-error" role="alert">${error}</div>
        @endif
        <form method="post" action="/registro">
            <div class="form-group">
                <label for="nombre">Nombre</label>
                <input id="nombre" name="nombre" maxlength="100" autocomplete="name" required
                       value="${form.nombre()}" aria-invalid="${"nombre".equals(campoError)}">
            </div>
            <div class="form-group">
                <label for="correo">Correo institucional</label>
                <input id="correo" type="email" name="correo" maxlength="120" autocomplete="email" required
                       placeholder="nombre@alumnos.ucn.cl" value="${form.correo()}" aria-invalid="${"correo".equals(campoError)}">
            </div>
            <div class="form-group">
                <label for="carrera">Carrera</label>
                <input id="carrera" name="carrera" maxlength="120" required
                       value="${form.carrera()}" aria-invalid="${"carrera".equals(campoError)}">
            </div>
            <div class="form-group">
                <label for="semestre">Semestre</label>
                <input id="semestre" type="number" name="semestre" min="1" max="12" required
                       placeholder="Número del 1 al 12" value="${form.semestre()}" aria-invalid="${"semestre".equals(campoError)}">
            </div>
            <div class="form-group">
                <label for="password">Contraseña</label>
                <input id="password" type="password" name="password" minlength="8" autocomplete="new-password" required
                       placeholder="Al menos 8 caracteres" aria-invalid="${"password".equals(campoError)}">
            </div>
            <div class="form-group">
                <label for="confirmacion">Confirmar contraseña</label>
                <input id="confirmacion" type="password" name="confirmacion" autocomplete="new-password" required
                       aria-invalid="${"confirmacion".equals(campoError)}">
            </div>
            <div class="form-group">
                <label for="codigo">Código de registro (solo si ya tienes ficha académica)</label>
                <input id="codigo" name="codigo" maxlength="36" autocomplete="one-time-code" value="${codigo}"
                       aria-invalid="${"codigo".equals(campoError)}">
            </div>
            <button type="submit" class="primary-btn">Registrarse</button>
        </form>
        <p><a href="/login">Volver a iniciar sesión</a></p>
    </main>
</body>
</html>
