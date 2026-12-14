package cl.ucn.app.service.talleres;

import cl.ucn.app.dto.talleres.NuevoTaller;
import cl.ucn.app.dto.talleres.PropuestaTaller;
import cl.ucn.app.dto.talleres.TallerResumen;
import cl.ucn.app.exception.RecursoNoEncontradoException;
import cl.ucn.app.exception.ReglaNegocioException;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.model.talleres.EstadoInscripcion;
import cl.ucn.app.model.talleres.EstadoTaller;
import cl.ucn.app.model.talleres.SalaTaller;
import cl.ucn.app.model.talleres.Taller;
import cl.ucn.app.repository.talleres.DocenteRepository;
import cl.ucn.app.repository.talleres.InscripcionRepository;
import cl.ucn.app.repository.talleres.SalaTallerRepository;
import cl.ucn.app.repository.talleres.TallerRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/** Casos de uso del catálogo de talleres: registrar, editar, proponer, aprobar, consultar y filtrar. */
public class TallerService {

    public static final int DIAS_LIMITE_SIN_DOCENTE = Taller.DIAS_LIMITE_SIN_DOCENTE;

    private final TallerRepository tallerRepository;
    private final SalaTallerRepository salaTallerRepository;
    private final DocenteRepository docenteRepository;
    private final InscripcionRepository inscripcionRepository;
    private final Clock clock;

    public TallerService(TallerRepository tallerRepository,
                         SalaTallerRepository salaTallerRepository,
                         DocenteRepository docenteRepository,
                         InscripcionRepository inscripcionRepository,
                         Clock clock) {
        this.tallerRepository = tallerRepository;
        this.salaTallerRepository = salaTallerRepository;
        this.docenteRepository = docenteRepository;
        this.inscripcionRepository = inscripcionRepository;
        this.clock = clock;
    }

    /** Constructor simplificado para pruebas que no requieren salas ni docentes. */
    public TallerService(TallerRepository tallerRepository, Clock clock) {
        this(tallerRepository, null, null, null, clock);
    }

    /** RF2 y RF3: registrar un taller con sala, cupo dependiente de la sala y docente opcional (>3 días). */
    public Taller registrar(NuevoTaller datos) {
        Taller taller = new Taller();
        aplicarDatosPlanificados(taller, datos);
        taller.setEstado(EstadoTaller.ACTIVO);
        return tallerRepository.save(taller);
    }

    /** Permite al administrador modificar un taller existente (fechas, horarios, sala/cupo, docente, datos). */
    public Taller editar(Long tallerId, NuevoTaller datos) {
        Taller taller = obtenerPorId(tallerId);
        aplicarDatosPlanificados(taller, datos);

        if (!taller.esSinLimiteCupo() && inscripcionRepository != null) {
            long inscritos = inscripcionRepository.countByTallerAndEstado(tallerId, EstadoInscripcion.INSCRITO);
            if (taller.getCupoMaximo() < inscritos) {
                throw new ReglaNegocioException(
                        "El cupo (" + taller.getCupoMaximo()
                                + ") no puede ser menor a los participantes ya inscritos (" + inscritos + ").");
            }
        }
        return tallerRepository.save(taller);
    }

    /** Permite al administrador cancelar (baja lógica) un taller, conservando el historial de inscripciones. */
    public Taller cancelar(Long tallerId) {
        Taller taller = obtenerPorId(tallerId);
        if (taller.getEstado() == EstadoTaller.CANCELADO) {
            throw new ReglaNegocioException("El taller ya se encuentra cancelado.");
        }
        taller.setEstado(EstadoTaller.CANCELADO);
        return tallerRepository.save(taller);
    }

    /** Un docente se ofrece como voluntario para dictar un taller; queda PENDIENTE hasta aprobación del admin. */
    public Taller proponer(Long docenteId, PropuestaTaller propuesta) {
        if (propuesta == null) {
            throw new ReglaNegocioException("Los datos de la propuesta son obligatorios.");
        }
        Usuario docente = buscarDocenteObligatorio(docenteId);

        String nombre = validarNombre(propuesta.nombre());
        String categoria = validarCategoria(propuesta.categoria());
        String descripcion = limpiarOpcional(propuesta.descripcion(), 500,
                "La descripción no puede superar los 500 caracteres.");

        Taller taller = new Taller();
        taller.setNombre(nombre);
        taller.setCategoria(categoria);
        taller.setDescripcion(descripcion);
        taller.setDocente(docente);
        taller.setEstado(EstadoTaller.PENDIENTE);
        return tallerRepository.save(taller);
    }

    /** El administrador revisa/modifica la planificación de una propuesta y la publica como taller ACTIVO. */
    public Taller aprobarPropuesta(Long tallerId, NuevoTaller datos) {
        Taller taller = obtenerPorId(tallerId);
        if (!taller.estaPendiente()) {
            throw new ReglaNegocioException("Solo se pueden aprobar propuestas en estado pendiente.");
        }
        aplicarDatosPlanificados(taller, datos);
        taller.setEstado(EstadoTaller.ACTIVO);
        return tallerRepository.save(taller);
    }

    /** El administrador rechaza una propuesta pendiente de un docente. */
    public Taller rechazarPropuesta(Long tallerId) {
        Taller taller = obtenerPorId(tallerId);
        if (!taller.estaPendiente()) {
            throw new ReglaNegocioException("Solo se pueden rechazar propuestas en estado pendiente.");
        }
        taller.setEstado(EstadoTaller.CANCELADO);
        return tallerRepository.save(taller);
    }

    /** RF8 y RF9: talleres disponibles (activos y no pasados), con filtros opcionales. */
    public List<TallerResumen> listarDisponibles(String categoria, LocalDate fecha) {
        return tallerRepository.buscarDisponibles(hoy(), categoria, fecha);
    }

    public TallerResumen obtenerResumen(Long id) {
        return tallerRepository.findResumenById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el taller " + id + "."));
    }

    public Taller obtenerPorId(Long id) {
        return tallerRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el taller " + id + "."));
    }

    public List<String> listarCategorias() {
        return tallerRepository.listarCategorias();
    }

    public List<SalaTaller> listarSalas() {
        return salaTallerRepository == null ? List.of() : salaTallerRepository.findAllOrdered();
    }

    public List<Usuario> listarDocentes() {
        return docenteRepository == null ? List.of() : docenteRepository.findDocentesActivos();
    }

    public List<TallerResumen> listarPorDocente(Long docenteId) {
        return tallerRepository.findByDocente(docenteId);
    }

    public List<Taller> listarPropuestasPendientes() {
        return tallerRepository.findPropuestasPendientes();
    }

    public List<Taller> listarPropuestasDeDocente(Long docenteId) {
        return tallerRepository.findPropuestasByDocente(docenteId);
    }

    public LocalDate hoy() {
        return LocalDate.now(clock);
    }

    // ---------- validaciones internas ----------

    private void aplicarDatosPlanificados(Taller taller, NuevoTaller datos) {
        if (datos == null) {
            throw new ReglaNegocioException("Los datos del taller son obligatorios.");
        }
        String nombre = validarNombre(datos.nombre());
        String categoria = validarCategoria(datos.categoria());

        LocalDate hoy = hoy();
        if (datos.fecha() == null) {
            throw new ReglaNegocioException("La fecha del taller es obligatoria.");
        }
        if (datos.fecha().isBefore(hoy)) {
            throw new ReglaNegocioException("La fecha del taller no puede ser anterior a hoy.");
        }

        if (datos.horaInicio() == null || datos.horaFin() == null) {
            throw new ReglaNegocioException("Las horas de inicio y término son obligatorias.");
        }
        if (!datos.horaInicio().isBefore(datos.horaFin())) {
            throw new ReglaNegocioException("La hora de inicio debe ser anterior a la hora de término.");
        }

        String descripcion = limpiarOpcional(datos.descripcion(), 500,
                "La descripción no puede superar los 500 caracteres.");
        String lugarTexto = limpiarOpcional(datos.lugar(), 100,
                "El lugar no puede superar los 100 caracteres.");

        // Sala y cupo dependiente de la sala
        SalaTaller sala = null;
        Integer cupoFinal;
        String lugarFinal;
        if (datos.salaId() != null) {
            if (salaTallerRepository == null) {
                throw new IllegalStateException("No se ha configurado el repositorio de salas.");
            }
            sala = salaTallerRepository.findById(datos.salaId())
                    .orElseThrow(() -> new ReglaNegocioException("La sala seleccionada no existe."));
            cupoFinal = resolverCupoSegunSala(sala, datos.cupoMaximo());
            if (sala.esSinLimite() && lugarTexto != null) {
                lugarFinal = sala.getCodigo() + " (" + lugarTexto + ")";
                if (lugarFinal.length() > 100) {
                    lugarFinal = lugarFinal.substring(0, 100);
                }
            } else {
                lugarFinal = sala.getCodigo();
            }
        } else {
            if (datos.cupoMaximo() == null || datos.cupoMaximo() <= 0) {
                throw new ReglaNegocioException("El cupo máximo debe ser un número entero mayor a cero.");
            }
            cupoFinal = datos.cupoMaximo();
            lugarFinal = lugarTexto;
        }

        // Docente asignado + regla obligatoria cuando faltan 3 días o menos
        Usuario docente = null;
        if (datos.docenteId() != null) {
            docente = buscarDocenteObligatorio(datos.docenteId());
        } else if (!datos.fecha().isAfter(hoy.plusDays(DIAS_LIMITE_SIN_DOCENTE))) {
            throw new ReglaNegocioException(
                    "Faltan " + DIAS_LIMITE_SIN_DOCENTE
                            + " días o menos para el taller: debe asignar un docente obligatoriamente.");
        }

        taller.setNombre(nombre);
        taller.setDescripcion(descripcion);
        taller.setCategoria(categoria);
        taller.setFecha(datos.fecha());
        taller.setHoraInicio(datos.horaInicio());
        taller.setHoraFin(datos.horaFin());
        taller.setSala(sala);
        taller.setLugar(lugarFinal);
        taller.setCupoMaximo(cupoFinal);
        taller.setDocente(docente);
    }

    private Integer resolverCupoSegunSala(SalaTaller sala, Integer cupoSolicitado) {
        if (sala.esSinLimite()) {
            return null;
        }
        if (sala.esCupoFijo()) {
            return sala.getCupoMaximo();
        }
        if (cupoSolicitado == null || !sala.admiteCupo(cupoSolicitado)) {
            throw new ReglaNegocioException(
                    "Para la sala " + sala.getCodigo() + " el cupo debe estar entre "
                            + sala.getCupoMinimo() + " y " + sala.getCupoMaximo() + ".");
        }
        return cupoSolicitado;
    }

    private Usuario buscarDocenteObligatorio(Long docenteId) {
        if (docenteId == null || docenteRepository == null) {
            throw new ReglaNegocioException("El docente seleccionado no es válido.");
        }
        return docenteRepository.findDocenteById(docenteId)
                .orElseThrow(() -> new ReglaNegocioException("El usuario seleccionado no tiene rol DOCENTE."));
    }

    private String validarNombre(String raw) {
        String nombre = raw == null ? "" : raw.trim();
        if (nombre.isEmpty()) {
            throw new ReglaNegocioException("El nombre del taller es obligatorio.");
        }
        if (nombre.length() > 120) {
            throw new ReglaNegocioException("El nombre del taller no puede superar los 120 caracteres.");
        }
        return nombre;
    }

    private String validarCategoria(String raw) {
        String categoria = raw == null ? "" : raw.trim();
        if (categoria.isEmpty()) {
            throw new ReglaNegocioException("La categoría del taller es obligatoria.");
        }
        if (categoria.length() > 50) {
            throw new ReglaNegocioException("La categoría no puede superar los 50 caracteres.");
        }
        return categoria.toUpperCase(Locale.ROOT);
    }

    private String limpiarOpcional(String valor, int maxLen, String mensajeError) {
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim();
        if (limpio.isEmpty()) {
            return null;
        }
        if (limpio.length() > maxLen) {
            throw new ReglaNegocioException(mensajeError);
        }
        return limpio;
    }
}
