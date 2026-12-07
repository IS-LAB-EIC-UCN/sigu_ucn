(() => {
    const formulario = document.getElementById("formulario-reserva");
    if (!formulario) {
        return;
    }

    const vehiculo = formulario.elements.namedItem("vehiculoId");
    const inicio = formulario.elements.namedItem("fechaHoraInicio");
    const fin = formulario.elements.namedItem("fechaHoraFin");
    const campos = [vehiculo, inicio, fin];
    const resultados = document.getElementById("reserva-resultados");
    const estado = document.getElementById("reserva-estado");
    const cantidad = document.getElementById("reserva-cantidad");
    const seleccion = document.getElementById("reserva-seleccion");
    const boton = formulario.querySelector('button[type="submit"]');

    const errorServidor = "No se pudo consultar la disponibilidad. Inténtalo nuevamente.";
    const erroresHttp = {
        400: ["PARAMETROS_INVALIDOS", "El intervalo no es válido. Revisa las fechas y el vehículo."],
        401: ["SESION_REQUERIDA", "Tu sesión expiró o no está activa. Vuelve a iniciar sesión."],
        403: ["ACCESO_DENEGADO", "Tu cuenta no tiene acceso a la consulta de disponibilidad."],
        404: ["VEHICULO_NO_DISPONIBLE", "El vehículo seleccionado no está disponible."],
        409: ["VEHICULO_CONFLICTO", "El vehículo ya tiene una reserva en ese horario."]
    };

    let numeroConsulta = 0;
    let temporizador;
    let solicitud;
    let parametrosVigentes = null;
    const codigosDisponibles = new Map();

    function leerParametros() {
        return new URLSearchParams(campos.map(campo => [campo.name, campo.value])).toString();
    }

    function actualizarSeleccion() {
        const radio = resultados.querySelector('input[name="estacionamientoId"]:checked');
        const codigo = radio && parametrosVigentes === leerParametros() && codigosDisponibles.get(radio.value);
        boton.disabled = !codigo;
        seleccion.textContent = codigo ? "Estacionamiento seleccionado: " + codigo : "";
    }

    function textoTarjeta(etiqueta, clase, texto) {
        const elemento = document.createElement(etiqueta);
        elemento.className = clase;
        elemento.textContent = texto;
        return elemento;
    }

    function crearTarjeta(espacio) {
        const esDocentes = espacio.tipo === "DOCENTES";
        const tarjeta = document.createElement("label");
        tarjeta.className = esDocentes ? "reserva-tarjeta reserva-tarjeta--docentes" : "reserva-tarjeta";

        const radio = document.createElement("input");
        radio.type = "radio";
        radio.name = "estacionamientoId";
        radio.value = espacio.id;
        radio.required = true;

        const simbolo = textoTarjeta("span", "reserva-tarjeta-simbolo", "P");
        simbolo.setAttribute("aria-hidden", "true");
        const estadoTarjeta = document.createElement("span");
        estadoTarjeta.className = "reserva-tarjeta-estado";
        estadoTarjeta.append(
            textoTarjeta("span", "reserva-tarjeta-disponible", "Disponible"),
            textoTarjeta("span", "reserva-tarjeta-seleccionada", "Seleccionado")
        );
        tarjeta.append(
            radio,
            simbolo,
            textoTarjeta("strong", "reserva-tarjeta-codigo", espacio.codigo),
            textoTarjeta("span", "reserva-tarjeta-tipo", esDocentes ? "Exclusivo para docentes" : "Común"),
            estadoTarjeta
        );
        return tarjeta;
    }

    function mostrarResultados(espacios, parametros) {
        const tarjetas = document.createDocumentFragment();
        for (const espacio of espacios) {
            if (typeof espacio?.id !== "string" || typeof espacio.codigo !== "string" || !espacio.codigo) {
                estado.textContent = errorServidor;
                codigosDisponibles.clear();
                return;
            }
            tarjetas.append(crearTarjeta(espacio));
            codigosDisponibles.set(espacio.id, espacio.codigo);
        }
        resultados.replaceChildren(tarjetas);
        parametrosVigentes = parametros;
        cantidad.textContent = "(" + espacios.length + ")";
        estado.textContent = espacios.length === 0
            ? "No hay estacionamientos disponibles para este intervalo."
            : "Selecciona un estacionamiento.";
    }

    async function consultar(parametros, numero) {
        const controlador = new AbortController();
        solicitud = controlador;
        try {
            const respuesta = await fetch(formulario.dataset.disponibilidad + "?" + parametros, {
                signal: controlador.signal,
                cache: "no-store",
                headers: { Accept: "application/json" }
            });
            const datos = await respuesta.json().catch(() => null);
            if (numero !== numeroConsulta) {
                return;
            }

            if (respuesta.ok && Array.isArray(datos?.estacionamientos)) {
                mostrarResultados(datos.estacionamientos, parametros);
            } else {
                const error = erroresHttp[respuesta.status];
                estado.textContent = error && error[0] === datos?.codigo ? error[1] : errorServidor;
            }
        } catch (error) {
            if (numero === numeroConsulta && error.name !== "AbortError") {
                estado.textContent = "No se pudo conectar con el servidor. Revisa tu conexión e inténtalo nuevamente.";
            }
        } finally {
            if (numero === numeroConsulta) {
                resultados.removeAttribute("aria-busy");
                solicitud = null;
            }
        }
    }

    function programarConsulta() {
        const numero = ++numeroConsulta;
        clearTimeout(temporizador);
        solicitud?.abort();
        parametrosVigentes = null;
        codigosDisponibles.clear();
        resultados.replaceChildren();
        resultados.removeAttribute("aria-busy");
        cantidad.textContent = "";
        actualizarSeleccion();

        if (campos.some(campo => campo.validity.badInput)) {
            estado.textContent = "El intervalo no es válido. Revisa las fechas ingresadas.";
        } else if (campos.some(campo => !campo.value)) {
            estado.textContent = "Selecciona tu vehículo e ingresa el inicio y el término.";
        } else if (campos.some(campo => !campo.validity.valid) || fin.valueAsNumber <= inicio.valueAsNumber) {
            estado.textContent = "El intervalo no es válido. El término debe ser posterior al inicio.";
        } else {
            estado.textContent = "Consultando disponibilidad…";
            resultados.setAttribute("aria-busy", "true");
            const parametros = leerParametros();
            temporizador = setTimeout(() => consultar(parametros, numero), 300);
        }
    }

    for (const campo of campos) {
        campo.addEventListener("input", programarConsulta);
        campo.addEventListener("change", programarConsulta);
    }
    resultados.addEventListener("change", actualizarSeleccion);
    formulario.addEventListener("submit", evento => {
        actualizarSeleccion();
        if (boton.disabled) {
            evento.preventDefault();
        }
    });
    window.addEventListener("pageshow", evento => {
        if (evento.persisted) {
            programarConsulta();
        }
    });
    programarConsulta();
})();
