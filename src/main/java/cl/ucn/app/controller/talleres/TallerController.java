package cl.ucn.app.controller.talleres;

import cl.ucn.app.dto.talleres.NuevoTaller;
import cl.ucn.app.dto.talleres.PropuestaTaller;
import cl.ucn.app.dto.talleres.TallerResumen;
import cl.ucn.app.exception.RecursoNoEncontradoException;
import cl.ucn.app.exception.ReglaNegocioException;
import cl.ucn.app.model.talleres.Taller;
import cl.ucn.app.service.talleres.InscripcionService;
import cl.ucn.app.service.talleres.TallerService;
import io.javalin.http.Context;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Objects;

/** Controlador del catálogo de talleres: listado, detalle, registro, edición (admin) y vistas/propuestas de docentes. */
public class TallerController extends ControladorBase {

    private final TallerService tallerService;
    private final InscripcionService inscripcionService;

    public TallerController(TallerService tallerService, InscripcionService inscripcionService) {
        this.tallerService = tallerService;
        this.inscripcionService = inscripcionService;
    }

    /** GET /talleres?categoria=X&fecha=yyyy-MM-dd */
    public void listar(Context ctx) {
        var sesion = requerirSesion(ctx);
        if (sesion.isEmpty()) return;

        String categoria = ctx.queryParam("categoria");
        String fechaTexto = ctx.queryParam("fecha");
        LocalDate fecha = null;
        Map<String, Object> model = modeloBase(ctx, sesion.get(), "Talleres");
        if (fechaTexto != null && !fechaTexto.isBlank()) {
            try {
                fecha = LocalDate.parse(fechaTexto);
            } catch (DateTimeParseException e) {
                model.put("flashError", "La fecha del filtro no es válida.");
            }
        }

        model.put("talleres", tallerService.listarDisponibles(categoria, fecha));
        model.put("categorias", tallerService.listarCategorias());
        model.put("categoriaSeleccionada", categoria == null ? "" : categoria);
        model.put("fechaSeleccionada", fecha == null ? "" : fecha.toString());
        model.put("hoy", tallerService.hoy());
        model.put("propuestasPendientes", sesion.get().esAdmin() ? tallerService.listarPropuestasPendientes().size() : 0);
        ctx.render("talleres/lista.jte", model);
    }

    /** GET /talleres/nuevo — formulario de creación (solo admin). */
    public void formularioNuevo(Context ctx) {
        var sesion = requerirAdmin(ctx);
        if (sesion.isEmpty()) return;

        Map<String, Object> model = modeloBase(ctx, sesion.get(), "Nuevo taller");
        agregarDatosFormulario(model, "nuevo", "/talleres", "", "", "", "", "", "", "", "", "", "");
        ctx.render("talleres/form.jte", model);
    }

    /** POST /talleres — valida y registra un nuevo taller (solo admin). */
    public void registrar(Context ctx) {
        var sesion = requerirAdmin(ctx);
        if (sesion.isEmpty()) return;

        String nombre = valorForm(ctx, "nombre");
        String categoria = valorForm(ctx, "categoria");
        String descripcion = valorForm(ctx, "descripcion");
        String fechaTxt = valorForm(ctx, "fecha");
        String horaInicioTxt = valorForm(ctx, "horaInicio");
        String horaFinTxt = valorForm(ctx, "horaFin");
        String lugar = valorForm(ctx, "lugar");
        String cupoTxt = valorForm(ctx, "cupoMaximo");
        String salaIdTxt = valorForm(ctx, "salaId");
        String docenteIdTxt = valorForm(ctx, "docenteId");

        try {
            NuevoTaller datos = construirDatosTaller(
                    nombre, descripcion, categoria, fechaTxt, horaInicioTxt, horaFinTxt,
                    lugar, cupoTxt, salaIdTxt, docenteIdTxt);
            Taller creado = tallerService.registrar(datos);
            flashOk(ctx, "Taller \"" + creado.getNombre() + "\" registrado correctamente.");
            ctx.redirect("/talleres/" + creado.getId());
        } catch (ReglaNegocioException e) {
            ctx.status(400);
            Map<String, Object> model = modeloBase(ctx, sesion.get(), "Nuevo taller");
            model.put("flashError", e.getMessage());
            agregarDatosFormulario(model, "nuevo", "/talleres", nombre, categoria, descripcion,
                    fechaTxt, horaInicioTxt, horaFinTxt, lugar, cupoTxt, salaIdTxt, docenteIdTxt);
            ctx.render("talleres/form.jte", model);
        }
    }

    /** GET /talleres/{id}/editar — formulario de edición de un taller existente (solo admin). */
    public void formularioEditar(Context ctx) {
        var sesion = requerirAdmin(ctx);
        if (sesion.isEmpty()) return;

        Long id = idDesdeRuta(ctx, "id");
        try {
            if (id == null) throw new RecursoNoEncontradoException("Taller no válido.");
            Taller taller = tallerService.obtenerPorId(id);
            Map<String, Object> model = modeloBase(ctx, sesion.get(), "Editar taller");
            agregarDatosDesdeEntidad(model, "editar", "/talleres/" + id + "/editar", taller);
            ctx.render("talleres/form.jte", model);
        } catch (RecursoNoEncontradoException e) {
            flashError(ctx, e.getMessage());
            ctx.redirect("/talleres");
        }
    }

    /** POST /talleres/{id}/editar — guarda cambios de un taller existente (solo admin). */
    public void editar(Context ctx) {
        var sesion = requerirAdmin(ctx);
        if (sesion.isEmpty()) return;

        Long id = idDesdeRuta(ctx, "id");
        if (id == null) {
            flashError(ctx, "Taller no válido.");
            ctx.redirect("/talleres");
            return;
        }

        String nombre = valorForm(ctx, "nombre");
        String categoria = valorForm(ctx, "categoria");
        String descripcion = valorForm(ctx, "descripcion");
        String fechaTxt = valorForm(ctx, "fecha");
        String horaInicioTxt = valorForm(ctx, "horaInicio");
        String horaFinTxt = valorForm(ctx, "horaFin");
        String lugar = valorForm(ctx, "lugar");
        String cupoTxt = valorForm(ctx, "cupoMaximo");
        String salaIdTxt = valorForm(ctx, "salaId");
        String docenteIdTxt = valorForm(ctx, "docenteId");

        try {
            NuevoTaller datos = construirDatosTaller(
                    nombre, descripcion, categoria, fechaTxt, horaInicioTxt, horaFinTxt,
                    lugar, cupoTxt, salaIdTxt, docenteIdTxt);
            Taller actualizado = tallerService.editar(id, datos);
            flashOk(ctx, "Taller \"" + actualizado.getNombre() + "\" actualizado correctamente.");
            ctx.redirect("/talleres/" + id);
        } catch (ReglaNegocioException e) {
            ctx.status(400);
            Map<String, Object> model = modeloBase(ctx, sesion.get(), "Editar taller");
            model.put("flashError", e.getMessage());
            agregarDatosFormulario(model, "editar", "/talleres/" + id + "/editar", nombre, categoria, descripcion,
                    fechaTxt, horaInicioTxt, horaFinTxt, lugar, cupoTxt, salaIdTxt, docenteIdTxt);
            ctx.render("talleres/form.jte", model);
        } catch (RecursoNoEncontradoException e) {
            flashError(ctx, e.getMessage());
            ctx.redirect("/talleres");
        }
    }

    /** POST /talleres/{id}/cancelar — marca el taller como CANCELADO (solo admin). */
    public void cancelar(Context ctx) {
        var sesion = requerirAdmin(ctx);
        if (sesion.isEmpty()) return;

        Long id = idDesdeRuta(ctx, "id");
        try {
            if (id == null) throw new RecursoNoEncontradoException("Taller no válido.");
            Taller cancelado = tallerService.cancelar(id);
            flashOk(ctx, "Taller \"" + cancelado.getNombre() + "\" cancelado correctamente.");
        } catch (ReglaNegocioException | RecursoNoEncontradoException e) {
            flashError(ctx, e.getMessage());
        }
        ctx.redirect("/talleres");
    }

    /** GET /talleres/{id} — detalle; admin y docente asignado ven inscritos y lista de espera. */
    public void detalle(Context ctx) {
        var sesion = requerirSesion(ctx);
        if (sesion.isEmpty()) return;

        Long id = idDesdeRuta(ctx, "id");
        try {
            if (id == null) throw new RecursoNoEncontradoException("Taller no válido.");
            TallerResumen taller = tallerService.obtenerResumen(id);
            Map<String, Object> model = modeloBase(ctx, sesion.get(), taller.nombre());
            model.put("taller", taller);
            model.put("hoy", tallerService.hoy());

            boolean esDocenteAsignado = sesion.get().esDocente()
                    && Objects.equals(taller.docenteId(), sesion.get().id());
            boolean puedeVerInscritos = sesion.get().esAdmin() || esDocenteAsignado;
            model.put("listado", puedeVerInscritos ? inscripcionService.listarInscritos(id) : null);
            model.put("puedeAnularInscritos", sesion.get().esAdmin());
            ctx.render("talleres/detalle.jte", model);
        } catch (RecursoNoEncontradoException e) {
            flashError(ctx, e.getMessage());
            ctx.redirect("/talleres");
        }
    }

    // ---------- Propuestas de docentes (ADMIN) ----------

    /** GET /talleres/propuestas — bandeja de propuestas pendientes (solo admin). */
    public void listarPropuestas(Context ctx) {
        var sesion = requerirAdmin(ctx);
        if (sesion.isEmpty()) return;

        Map<String, Object> model = modeloBase(ctx, sesion.get(), "Propuestas de docentes");
        model.put("propuestas", tallerService.listarPropuestasPendientes());
        ctx.render("talleres/propuestas.jte", model);
    }

    /** GET /talleres/{id}/revisar — el admin revisa y planifica una propuesta pendiente. */
    public void formularioRevisar(Context ctx) {
        var sesion = requerirAdmin(ctx);
        if (sesion.isEmpty()) return;

        Long id = idDesdeRuta(ctx, "id");
        try {
            if (id == null) throw new RecursoNoEncontradoException("Propuesta no válida.");
            Taller propuesta = tallerService.obtenerPorId(id);
            if (!propuesta.estaPendiente()) {
                flashError(ctx, "Esta propuesta ya fue procesada.");
                ctx.redirect("/talleres/propuestas");
                return;
            }
            Map<String, Object> model = modeloBase(ctx, sesion.get(), "Revisar y aprobar propuesta");
            agregarDatosDesdeEntidad(model, "revisar", "/talleres/" + id + "/aprobar", propuesta);
            ctx.render("talleres/form.jte", model);
        } catch (RecursoNoEncontradoException e) {
            flashError(ctx, e.getMessage());
            ctx.redirect("/talleres/propuestas");
        }
    }

    /** POST /talleres/{id}/aprobar — el admin aprueba y publica la propuesta con la planificación definida. */
    public void aprobarPropuesta(Context ctx) {
        var sesion = requerirAdmin(ctx);
        if (sesion.isEmpty()) return;

        Long id = idDesdeRuta(ctx, "id");
        if (id == null) {
            flashError(ctx, "Propuesta no válida.");
            ctx.redirect("/talleres/propuestas");
            return;
        }

        String nombre = valorForm(ctx, "nombre");
        String categoria = valorForm(ctx, "categoria");
        String descripcion = valorForm(ctx, "descripcion");
        String fechaTxt = valorForm(ctx, "fecha");
        String horaInicioTxt = valorForm(ctx, "horaInicio");
        String horaFinTxt = valorForm(ctx, "horaFin");
        String lugar = valorForm(ctx, "lugar");
        String cupoTxt = valorForm(ctx, "cupoMaximo");
        String salaIdTxt = valorForm(ctx, "salaId");
        String docenteIdTxt = valorForm(ctx, "docenteId");

        try {
            NuevoTaller datos = construirDatosTaller(
                    nombre, descripcion, categoria, fechaTxt, horaInicioTxt, horaFinTxt,
                    lugar, cupoTxt, salaIdTxt, docenteIdTxt);
            Taller publicado = tallerService.aprobarPropuesta(id, datos);
            flashOk(ctx, "Propuesta \"" + publicado.getNombre() + "\" aprobada y publicada.");
            ctx.redirect("/talleres/" + publicado.getId());
        } catch (ReglaNegocioException e) {
            ctx.status(400);
            Map<String, Object> model = modeloBase(ctx, sesion.get(), "Revisar y aprobar propuesta");
            model.put("flashError", e.getMessage());
            agregarDatosFormulario(model, "revisar", "/talleres/" + id + "/aprobar", nombre, categoria, descripcion,
                    fechaTxt, horaInicioTxt, horaFinTxt, lugar, cupoTxt, salaIdTxt, docenteIdTxt);
            ctx.render("talleres/form.jte", model);
        } catch (RecursoNoEncontradoException e) {
            flashError(ctx, e.getMessage());
            ctx.redirect("/talleres/propuestas");
        }
    }

    /** POST /talleres/{id}/rechazar — el admin rechaza una propuesta pendiente. */
    public void rechazarPropuesta(Context ctx) {
        var sesion = requerirAdmin(ctx);
        if (sesion.isEmpty()) return;

        Long id = idDesdeRuta(ctx, "id");
        try {
            if (id == null) throw new RecursoNoEncontradoException("Propuesta no válida.");
            Taller rechazada = tallerService.rechazarPropuesta(id);
            flashOk(ctx, "Propuesta \"" + rechazada.getNombre() + "\" rechazada.");
        } catch (ReglaNegocioException | RecursoNoEncontradoException e) {
            flashError(ctx, e.getMessage());
        }
        ctx.redirect("/talleres/propuestas");
    }

    // ---------- Vistas del DOCENTE ----------

    /** GET /docente/talleres — talleres asignados al docente y sus propuestas pendientes. */
    public void misTalleresDocente(Context ctx) {
        var sesion = requerirDocente(ctx);
        if (sesion.isEmpty()) return;

        Map<String, Object> model = modeloBase(ctx, sesion.get(), "Mis talleres asignados");
        model.put("talleresAsignados", tallerService.listarPorDocente(sesion.get().id()));
        model.put("misPropuestas", tallerService.listarPropuestasDeDocente(sesion.get().id()));
        ctx.render("talleres/docente-talleres.jte", model);
    }

    /** GET /docente/proponer — formulario para que un docente se ofrezca como voluntario. */
    public void formularioProponer(Context ctx) {
        var sesion = requerirDocente(ctx);
        if (sesion.isEmpty()) return;

        Map<String, Object> model = modeloBase(ctx, sesion.get(), "Proponer taller");
        model.put("nombre", "");
        model.put("categoria", "");
        model.put("descripcion", "");
        ctx.render("talleres/proponer.jte", model);
    }

    /** POST /docente/proponer — registra una propuesta pendiente de aprobación del administrador. */
    public void proponer(Context ctx) {
        var sesion = requerirDocente(ctx);
        if (sesion.isEmpty()) return;

        String nombre = valorForm(ctx, "nombre");
        String categoria = valorForm(ctx, "categoria");
        String descripcion = valorForm(ctx, "descripcion");

        try {
            Taller creada = tallerService.proponer(sesion.get().id(), new PropuestaTaller(nombre, categoria, descripcion));
            flashOk(ctx, "Propuesta \"" + creada.getNombre() + "\" enviada. Quedará publicada cuando el administrador la apruebe.");
            ctx.redirect("/docente/talleres");
        } catch (ReglaNegocioException e) {
            ctx.status(400);
            Map<String, Object> model = modeloBase(ctx, sesion.get(), "Proponer taller");
            model.put("flashError", e.getMessage());
            model.put("nombre", nombre);
            model.put("categoria", categoria);
            model.put("descripcion", descripcion);
            ctx.render("talleres/proponer.jte", model);
        }
    }

    // ---------- utilidades privadas ----------

    private NuevoTaller construirDatosTaller(String nombre, String descripcion, String categoria,
                                             String fechaTxt, String horaInicioTxt, String horaFinTxt,
                                             String lugar, String cupoTxt, String salaIdTxt, String docenteIdTxt) {
        LocalDate fecha = parsearFecha(fechaTxt);
        LocalTime horaInicio = parsearHora(horaInicioTxt, "hora de inicio");
        LocalTime horaFin = parsearHora(horaFinTxt, "hora de término");
        Long salaId = parsearIdOpcional(salaIdTxt, "sala");
        Long docenteId = parsearIdOpcional(docenteIdTxt, "docente");

        if (salaId == null) {
            throw new ReglaNegocioException("Debe seleccionar una sala (o \"SIN SALA ASIGNADA\").");
        }
        Integer cupo = cupoTxt.isEmpty() ? null : parsearEntero(cupoTxt, "cupo máximo");

        return new NuevoTaller(
                nombre, descripcion, categoria, fecha, horaInicio, horaFin,
                lugar, cupo, salaId, docenteId);
    }

    private void agregarDatosDesdeEntidad(Map<String, Object> model, String modo, String accion, Taller t) {
        agregarDatosFormulario(
                model,
                modo,
                accion,
                t.getNombre() == null ? "" : t.getNombre(),
                t.getCategoria() == null ? "" : t.getCategoria(),
                t.getDescripcion() == null ? "" : t.getDescripcion(),
                t.getFecha() == null ? "" : t.getFecha().toString(),
                t.getHoraInicio() == null ? "" : t.getHoraInicio().toString(),
                t.getHoraFin() == null ? "" : t.getHoraFin().toString(),
                t.getLugar() == null ? "" : t.getLugar(),
                t.getCupoMaximo() == null ? "" : String.valueOf(t.getCupoMaximo()),
                t.getSala() == null ? "" : String.valueOf(t.getSala().getId()),
                t.getDocente() == null ? "" : String.valueOf(t.getDocente().getId())
        );
    }

    private void agregarDatosFormulario(Map<String, Object> model, String modo, String accionFormulario,
                                        String nombre, String categoria, String descripcion,
                                        String fecha, String horaInicio, String horaFin,
                                        String lugar, String cupoMaximo, String salaId, String docenteId) {
        model.put("modo", modo);
        model.put("accionFormulario", accionFormulario);
        model.put("nombre", nombre);
        model.put("categoria", categoria);
        model.put("descripcion", descripcion);
        model.put("fecha", fecha);
        model.put("horaInicio", horaInicio);
        model.put("horaFin", horaFin);
        model.put("lugar", lugar);
        model.put("cupoMaximo", cupoMaximo);
        model.put("salaId", salaId);
        model.put("docenteId", docenteId);
        model.put("salas", tallerService.listarSalas());
        model.put("docentes", tallerService.listarDocentes());
    }

    private String valorForm(Context ctx, String campo) {
        String v = ctx.formParam(campo);
        return v == null ? "" : v.trim();
    }

    private LocalDate parsearFecha(String texto) {
        if (texto.isEmpty()) {
            throw new ReglaNegocioException("La fecha del taller es obligatoria.");
        }
        try {
            return LocalDate.parse(texto);
        } catch (DateTimeParseException e) {
            throw new ReglaNegocioException("El formato de la fecha no es válido.");
        }
    }

    private LocalTime parsearHora(String texto, String etiqueta) {
        if (texto.isEmpty()) {
            throw new ReglaNegocioException("La " + etiqueta + " es obligatoria.");
        }
        try {
            return LocalTime.parse(texto);
        } catch (DateTimeParseException e) {
            throw new ReglaNegocioException("El formato de la " + etiqueta + " no es válido.");
        }
    }

    private Integer parsearEntero(String texto, String etiqueta) {
        if (texto.isEmpty()) {
            throw new ReglaNegocioException("El " + etiqueta + " es obligatorio.");
        }
        try {
            return Integer.parseInt(texto);
        } catch (NumberFormatException e) {
            throw new ReglaNegocioException("El " + etiqueta + " debe ser un número entero válido.");
        }
    }

    private Long parsearIdOpcional(String texto, String etiqueta) {
        if (texto == null || texto.isEmpty()) {
            return null;
        }
        try {
            return Long.parseLong(texto);
        } catch (NumberFormatException e) {
            throw new ReglaNegocioException("La selección de " + etiqueta + " no es válida.");
        }
    }
}
