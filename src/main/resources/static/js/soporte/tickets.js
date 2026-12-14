document.addEventListener("DOMContentLoaded", () => {

    const formulario = document.getElementById("formTicket");
    const mensaje = document.getElementById("mensajeTicket");

    const tickets = document.getElementById("ticketPendiente");
    const tecnicos = document.getElementById("tecnicoAsignacion");
    const btnAsignar = document.getElementById("btnAsignarTicket");
    const mensajeAsignacion =
        document.getElementById("mensajeAsignacion");
    const ticketsResolucion = document.getElementById("ticketResolucion");
    const btnIniciarResolucion =
        document.getElementById("btnIniciarResolucion");
    const mensajeResolucion = document.getElementById("mensajeResolucion");
    const ticketsCierre = document.getElementById("ticketCierre");
    const resolucionCierre = document.getElementById("resolucionCierre");
    const btnCerrarTicket = document.getElementById("btnCerrarTicket");
    const mensajeCierre = document.getElementById("mensajeCierre");

    const ticketClasificacion = document.getElementById("ticketClasificacion");
    const categoriaClasificacion = document.getElementById("categoriaClasificacion");
    const btnClasificar = document.getElementById("btnClasificarTicket");
    const mensajeClasificacion = document.getElementById("mensajeClasificacion");

    const ticketPrioridad = document.getElementById("ticketPrioridad");
    const prioridadTicket = document.getElementById("prioridadTicket");
    const prioridadActual = document.getElementById("prioridadActual");
    const btnDefinirPrioridad = document.getElementById("btnDefinirPrioridad");
    const mensajePrioridad = document.getElementById("mensajePrioridad");
    let ticketsParaPrioridad = [];

    const ticketComentario = document.getElementById("ticketComentario");
    const contenidoComentario = document.getElementById("contenidoComentario");
    const listaComentarios = document.getElementById("listaComentarios");
    const estadoComentario = document.getElementById("estadoComentario");
    const btnActualizarComentarios = document.getElementById("btnActualizarComentarios");
    const btnAgregarComentario = document.getElementById("btnAgregarComentario");
    const mensajeComentario = document.getElementById("mensajeComentario");
    const btnVerHistorial = document.getElementById("btnVerHistorial");
    const listaHistorial = document.getElementById("listaHistorial");
    const btnFiltrarTickets = document.getElementById("btnFiltrarTickets");
    const listaTicketsFiltrados = document.getElementById("listaTicketsFiltrados");
    const mensajeFiltros = document.getElementById("mensajeFiltros");
    const formUsuario = document.getElementById("formUsuario");
    const mensajeUsuario = document.getElementById("mensajeUsuario");
    let ticketsParaComentarios = [];
    let versionComentarios = 0;
    let versionTicketsComentarios = 0;
    let enviandoComentario = false;

    const csrf = document.querySelector('[name="csrfToken"]')?.value;

    async function peticion(url, opciones = {}) {
        const respuesta = await fetch(url, {
            credentials: "same-origin", ...opciones
        });

        const resultado = await respuesta.json();

        if (!respuesta.ok) {
            throw new Error(resultado.mensaje || "Error de solicitud.");
        }
        return resultado;
    }

    function informar(elemento, texto, error = false) {
        elemento.textContent = texto;
        elemento.style.color = error ? "#b42318" : "#20744e";
    }

    function completarSelector(
        select, elementos, textoVacio, etiqueta) {
        select.replaceChildren();

        if (!elementos.length) {
            select.add(new Option(textoVacio, ""));
            return;
        }

        select.add(new Option("Seleccione una opción", ""));

        elementos.forEach(elemento => {
            select.add(new Option(etiqueta(elemento), String(elemento.id)
            ));
        });
    }

    async function cargarDatosAsignacion() {
        if (!tickets || !tecnicos) return;

        try {
            const [pendientes, disponibles] = await Promise.all([
                peticion("/api/soporte/tickets/pendientes"),
                peticion("/api/soporte/tecnicos")
            ]);

            completarSelector(tickets, pendientes.datos, "Sin tickets pendientes", ticket => `#${ticket.id} — ${ticket.titulo}`);
            completarSelector(tecnicos, disponibles.datos, "Sin técnicos disponibles", tecnico => `${tecnico.nombre} (#${tecnico.id})`);

        } catch (error) {
            informar(mensajeAsignacion, error.message, true);
        }
    }

    async function cargarTicketsAsignados() {
        if (!ticketsResolucion) return;

        try {
            const resultado = await peticion("/api/soporte/tickets/asignados");
            completarSelector(
                ticketsResolucion,
                resultado.datos,
                "Sin tickets asignados",
                ticket => `#${ticket.id} — ${ticket.titulo}`
            );
        } catch (error) {
            informar(mensajeResolucion, error.message, true);
        }
    }

    async function cargarTicketsEnResolucion() {
        if (!ticketsCierre) return;

        try {
            const resultado = await peticion("/api/soporte/tickets/en-resolucion");
            completarSelector(
                ticketsCierre,
                resultado.datos,
                "Sin tickets en resolución",
                ticket => `#${ticket.id} — ${ticket.titulo}`
            );
        } catch (error) {
            informar(mensajeCierre, error.message, true);
        }
    }

    async function cargarDatosClasificacion() {
        if (!ticketClasificacion || !categoriaClasificacion) return;
        try {
            const [asignados, enResolucion, categorias] = await Promise.all([
                peticion("/api/soporte/tickets/asignados"),
                peticion("/api/soporte/tickets/en-resolucion"),
                peticion("/api/soporte/categorias")
            ]);
            const ticketsSinClasificar = [...asignados.datos, ...enResolucion.datos]
                .filter(ticket => ticket.categoria === "Sin clasificar");

            completarSelector(
                ticketClasificacion,
                ticketsSinClasificar,
                "Sin tickets para clasificar",
                ticket => `#${ticket.id} — ${ticket.titulo}`
            );
            completarSelector(categoriaClasificacion, categorias.datos,
                "Sin categorías disponibles", categoria => categoria.nombre);
        } catch (error) {
            informar(mensajeClasificacion, error.message, true);
        }
    }

    function mostrarPrioridadActual() {
        if (!ticketPrioridad || !prioridadTicket || !prioridadActual) return;
        const seleccionado = ticketsParaPrioridad.find(t => String(t.id) === ticketPrioridad.value);
        const actual = seleccionado?.prioridad;
        prioridadActual.textContent = seleccionado ? `Prioridad actual: ${actual}` : "";
        prioridadTicket.value = actual === "Sin definir" || !actual ? "" : actual;
    }

    async function cargarDatosPrioridad(idSeleccionado = ticketPrioridad?.value) {
        if (!ticketPrioridad || !prioridadTicket) return;
        try {
            const [asignados, enResolucion] = await Promise.all([
                peticion("/api/soporte/tickets/asignados"),
                peticion("/api/soporte/tickets/en-resolucion")
            ]);
            ticketsParaPrioridad = [...asignados.datos, ...enResolucion.datos];
            completarSelector(ticketPrioridad, ticketsParaPrioridad,
                "Sin tickets disponibles", t => `#${t.id} — ${t.titulo} (${t.prioridad})`);
            if (ticketsParaPrioridad.some(t => String(t.id) === idSeleccionado)) {
                ticketPrioridad.value = idSeleccionado;
            }
            mostrarPrioridadActual();
        } catch (error) {
            informar(mensajePrioridad, error.message, true);
        }
    }

    function bloquearComentario(bloqueado) {
        contenidoComentario.disabled = bloqueado;
        btnAgregarComentario.disabled = bloqueado;
    }

    function mostrarComentarios(comentarios) {
        listaComentarios.replaceChildren();
        if (!comentarios.length) {
            listaComentarios.textContent = "Todavía no hay comentarios.";
            return;
        }
        comentarios.forEach(comentario => {
            const item = document.createElement("article");
            item.style.borderBottom = "1px solid #c9d2df";
            item.style.padding = "10px 0";
            const encabezado = document.createElement("strong");
            const fecha = new Date(comentario.fecha);
            encabezado.textContent = `${comentario.autor} — ${fecha.toLocaleString("es-CL")}`;
            const texto = document.createElement("p");
            texto.style.whiteSpace = "pre-wrap";
            texto.style.overflowWrap = "anywhere";
            texto.textContent = comentario.contenido;
            item.append(encabezado, texto);
            listaComentarios.append(item);
        });
    }

    async function cargarComentarios() {
        const version = ++versionComentarios;
        const id = ticketComentario.value;
        const ticket = ticketsParaComentarios.find(t => String(t.id) === id);
        bloquearComentario(true);
        listaComentarios.replaceChildren();
        estadoComentario.textContent = ticket ? `Estado: ${ticket.estado}` : "";
        if (!ticket) return;
        try {
            const resultado = await peticion(`/api/soporte/tickets/${id}/comentarios`);
            if (version !== versionComentarios) return;
            mostrarComentarios(resultado.datos);
            if (ticket.estado === "CERRADO") {
                estadoComentario.textContent += " — Solo lectura";
            } else if (!enviandoComentario) {
                bloquearComentario(false);
            }
        } catch (error) {
            if (version !== versionComentarios) return;
            informar(mensajeComentario, error.message, true);
        }
    }

    async function cargarTicketsParaComentarios() {
        if (!ticketComentario) return;
        const version = ++versionTicketsComentarios;
        ++versionComentarios;
        bloquearComentario(true);
        try {
            const resultado = await peticion("/api/soporte/tickets/para-comentarios");
            if (version !== versionTicketsComentarios) return;
            const id = ticketComentario.value;
            ticketsParaComentarios = resultado.datos;
            completarSelector(ticketComentario, ticketsParaComentarios,
                "Sin tickets disponibles", t => `#${t.id} — ${t.titulo} (${t.estado})`);
            if (ticketsParaComentarios.some(t => String(t.id) === id)) {
                ticketComentario.value = id;
            } else {
                contenidoComentario.value = "";
            }
            await cargarComentarios();
        } catch (error) {
            if (version !== versionTicketsComentarios) return;
            ticketsParaComentarios = [];
            completarSelector(ticketComentario, [], "No se pudieron cargar los tickets", () => "");
            listaComentarios.replaceChildren();
            estadoComentario.textContent = "";
            contenidoComentario.value = "";
            informar(mensajeComentario, error.message, true);
        }
    }

    ticketComentario?.addEventListener("change", () => {
        contenidoComentario.value = "";
        mensajeComentario.textContent = "";
        cargarComentarios();
    });

    btnActualizarComentarios?.addEventListener("click", () => {
        mensajeComentario.textContent = "";
        cargarTicketsParaComentarios();
    });

    btnVerHistorial?.addEventListener("click", async () => {
        const id = ticketComentario.value;
        listaHistorial.replaceChildren();
        if (!id) return informar(mensajeComentario, "Seleccione un ticket para consultar su historial.", true);
        try {
            const resultado = await peticion(`/api/soporte/tickets/${id}/historial`);
            if (!resultado.datos.length) return listaHistorial.textContent = "Este ticket todavía no tiene historial.";
            resultado.datos.forEach(cambio => {
                const item = document.createElement("p");
                item.textContent = `${new Date(cambio.fecha).toLocaleString("es-CL")} — ${cambio.autor}: ${cambio.accion}`;
                listaHistorial.append(item);
            });
        } catch (error) { informar(mensajeComentario, error.message, true); }
    });

    btnFiltrarTickets?.addEventListener("click", async () => {
        const parametros = new URLSearchParams();
        const estado = document.getElementById("filtroEstado").value;
        const prioridad = document.getElementById("filtroPrioridad").value;
        const tecnicoId = document.getElementById("filtroTecnico").value;
        if (estado) parametros.set("estado", estado);
        if (prioridad) parametros.set("prioridad", prioridad);
        if (tecnicoId) parametros.set("tecnicoId", tecnicoId);
        listaTicketsFiltrados.replaceChildren();
        try {
            const resultado = await peticion(`/api/soporte/tickets?${parametros}`);
            if (!resultado.datos.length) return informar(mensajeFiltros, "No hay tickets con esos filtros.");
            informar(mensajeFiltros, `${resultado.datos.length} ticket(s).`);
            resultado.datos.forEach(ticket => {
                const item = document.createElement("p");
                item.textContent = `#${ticket.id} — ${ticket.titulo} | ${ticket.estado} | ${ticket.prioridad}`;
                listaTicketsFiltrados.append(item);
            });
        } catch (error) { informar(mensajeFiltros, error.message, true); }
    });

    formUsuario?.addEventListener("submit", async evento => {
        evento.preventDefault();
        const datos = Object.fromEntries(new FormData(formUsuario).entries());
        delete datos.csrfToken;
        try {
            const resultado = await peticion("/api/soporte/usuarios", {
                method: "POST", headers: {"Content-Type": "application/json", "X-CSRF-Token": csrf},
                body: JSON.stringify(datos)
            });
            informar(mensajeUsuario, resultado.mensaje);
            formUsuario.reset();
        } catch (error) { informar(mensajeUsuario, error.message, true); }
    });

    btnAgregarComentario?.addEventListener("click", async () => {
        const id = ticketComentario.value;
        const contenido = contenidoComentario.value.trim();
        if (!id || !contenido || contenido.length > 2000) {
            informar(mensajeComentario, "Seleccione un ticket y escriba un comentario de hasta 2000 caracteres.", true);
            return;
        }
        enviandoComentario = true;
        bloquearComentario(true);
        ticketComentario.disabled = true;
        btnActualizarComentarios.disabled = true;
        try {
            const resultado = await peticion(`/api/soporte/tickets/${id}/comentarios`, {
                method: "POST",
                headers: {"Content-Type": "application/json", "X-CSRF-Token": csrf},
                body: JSON.stringify({contenido})
            });
            contenidoComentario.value = "";
            informar(mensajeComentario, resultado.mensaje);
        } catch (error) {
            informar(mensajeComentario, error.message, true);
        } finally {
            enviandoComentario = false;
            ticketComentario.disabled = false;
            btnActualizarComentarios.disabled = false;
            await cargarTicketsParaComentarios();
        }
    });

    ticketPrioridad?.addEventListener("change", mostrarPrioridadActual);

    btnDefinirPrioridad?.addEventListener("click", async () => {
        if (!ticketPrioridad.value || !prioridadTicket.value) {
            informar(mensajePrioridad, "Seleccione un ticket y una prioridad.", true);
            return;
        }
        const id = ticketPrioridad.value;
        btnDefinirPrioridad.disabled = true;
        try {
            const resultado = await peticion(`/api/soporte/tickets/${id}/prioridad`, {
                method: "PUT",
                headers: {"Content-Type": "application/json", "X-CSRF-Token": csrf},
                body: JSON.stringify({prioridad: prioridadTicket.value})
            });
            informar(mensajePrioridad, resultado.mensaje);
            await cargarDatosPrioridad(id);
        } catch (error) {
            informar(mensajePrioridad, error.message, true);
        } finally {
            btnDefinirPrioridad.disabled = false;
        }
    });

    btnClasificar?.addEventListener("click", async () => {
        if (!ticketClasificacion.value || !categoriaClasificacion.value) {
            informar(mensajeClasificacion, "Seleccione un ticket y una categoría.", true);
            return;
        }
        btnClasificar.disabled = true;
        try {
            const resultado = await peticion(
                `/api/soporte/tickets/${ticketClasificacion.value}/categoria`, {
                    method: "PUT",
                    headers: {"Content-Type": "application/json", "X-CSRF-Token": csrf},
                    body: JSON.stringify({categoriaId: Number(categoriaClasificacion.value)})
                });
            informar(mensajeClasificacion, resultado.mensaje);
            await cargarDatosClasificacion();
        } catch (error) {
            informar(mensajeClasificacion, error.message, true);
        } finally {
            btnClasificar.disabled = false;
        }
    });

    formulario?.addEventListener("submit", async (evento) => {
        evento.preventDefault();

        const boton = formulario.querySelector('[type="submit"]');
        boton.disabled = true;

        try {
            const datos = await peticion(formulario.action, {method: "POST", body: new FormData(formulario)});
            informar(mensaje, datos.mensaje);
            formulario.reset();
            await Promise.all([cargarDatosAsignacion(), cargarTicketsParaComentarios()]);

        } catch (error) {
            informar(mensaje, error.message, true);
        } finally {
            boton.disabled = false;
        }
    });

    btnAsignar?.addEventListener("click", async () => {

        if (!tickets.value || !tecnicos.value) {
            informar(mensajeAsignacion, "Seleccione un ticket y un técnico.", true);
            return;
        }

        btnAsignar.disabled = true;

        try {
            const resultado = await peticion(
                `/api/soporte/tickets/${tickets.value}/asignacion`,
                {
                    method: "PUT",
                    headers: {"Content-Type": "application/json", "X-CSRF-Token": csrf},
                    body: JSON.stringify({tecnicoId: Number(tecnicos.value)
                    })
                }
            );

            informar(mensajeAsignacion, resultado.mensaje);
            await Promise.all([cargarDatosAsignacion(), cargarTicketsParaComentarios()]);

        } catch (error) {
            informar(mensajeAsignacion, error.message, true);
        } finally {
            btnAsignar.disabled = false;
        }
    });

    btnIniciarResolucion?.addEventListener("click", async () => {
        if (!ticketsResolucion.value) {
            informar(mensajeResolucion, "Seleccione un ticket asignado.", true);
            return;
        }

        btnIniciarResolucion.disabled = true;

        try {
            const resultado = await peticion(
                `/api/soporte/tickets/${ticketsResolucion.value}/resolucion`,
                {
                    method: "PUT",
                    headers: {"X-CSRF-Token": csrf}
                }
            );

            informar(mensajeResolucion, resultado.mensaje);
            await Promise.all([cargarTicketsAsignados(), cargarTicketsEnResolucion(), cargarDatosClasificacion(), cargarDatosPrioridad(), cargarTicketsParaComentarios()]);
        } catch (error) {
            informar(mensajeResolucion, error.message, true);
        } finally {
            btnIniciarResolucion.disabled = false;
        }
    });

    btnCerrarTicket?.addEventListener("click", async () => {
        if (!ticketsCierre.value || !resolucionCierre.value.trim()) {
            informar(mensajeCierre, "Seleccione un ticket y escriba la resolución.", true);
            return;
        }

        btnCerrarTicket.disabled = true;

        try {
            const resultado = await peticion(
                `/api/soporte/tickets/${ticketsCierre.value}/cierre`,
                {
                    method: "PUT",
                    headers: {"Content-Type": "application/json", "X-CSRF-Token": csrf},
                    body: JSON.stringify({resolucion: resolucionCierre.value})
                }
            );

            informar(mensajeCierre, resultado.mensaje);
            resolucionCierre.value = "";
            await Promise.all([cargarTicketsEnResolucion(), cargarDatosClasificacion(), cargarDatosPrioridad(), cargarTicketsParaComentarios()]);
        } catch (error) {
            informar(mensajeCierre, error.message, true);
        } finally {
            btnCerrarTicket.disabled = false;
        }
    });

    cargarDatosAsignacion();
    cargarTicketsAsignados();
    cargarTicketsEnResolucion();
    cargarDatosClasificacion();
    cargarDatosPrioridad();
    cargarTicketsParaComentarios();
});
