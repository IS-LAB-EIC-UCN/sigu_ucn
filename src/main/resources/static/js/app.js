const formulario = document.getElementById("loginForm");

formulario.addEventListener("submit", function (evento) {
    const correo = formulario.elements.correo;
    correo.value = correo.value.trim();
    if (!correo.value || !formulario.elements.password.value.trim()) {
        evento.preventDefault();
        alert("Ingresa tu correo y contraseña.");
    }
});
