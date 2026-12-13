@param String error
@param String mensaje = null

<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Iniciar sesión - SIGU-UCN</title>
    <link rel="stylesheet" href="/css/styles.css">
    <script src="/js/app.js" defer></script>
</head>
<body class="login-body">
    <main class="login-card">
        <h1>SIGU-UCN</h1>
        <h2>Iniciar sesión</h2>
        @if(error != null && !error.isBlank())
            <div class="alert-error" role="alert">${error}</div>
        @endif
        @if(mensaje != null)
            <div class="alert-success" role="status">${mensaje}</div>
        @endif
        <form id="loginForm" method="post" action="/login">
            <div class="form-group">
                <label for="correo">Correo</label>
                <input id="correo" type="email" name="correo" autocomplete="username" required>
            </div>
            <div class="form-group">
                <label for="password">Contraseña</label>
                <input id="password" type="password" name="password" autocomplete="current-password" required>
            </div>
            <button type="submit" class="primary-btn">Ingresar</button>
        </form>
        <p><a href="/registro">Crear cuenta de estudiante</a></p>
    </main>
</body>
</html>
