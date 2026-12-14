package cl.ucn.app.routes.soporte;

import cl.ucn.app.controller.soporte.AsignacionController;
import cl.ucn.app.controller.soporte.ClasificacionController;
import cl.ucn.app.controller.soporte.ComentarioController;
import cl.ucn.app.controller.soporte.PaginaSoporteController;
import cl.ucn.app.controller.soporte.ResolucionController;
import cl.ucn.app.controller.soporte.TicketController;
import cl.ucn.app.controller.soporte.UsuarioController;
import cl.ucn.app.repository.UsuarioRepository;
import cl.ucn.app.repository.soporte.*;
import cl.ucn.app.service.soporte.*;

public final class ModuloSoporte {
    private final AutorizacionSoporte autorizacion;
    private final CreacionTicketService creacion;
    private final AsignacionService asignacion;
    private final ResolucionService resolucion;
    private final ClasificacionService clasificacion;
    private final ComentarioService comentarios;
    private final HistorialService historial;
    private final ConsultaTicketService consulta;
    private final RegistroUsuarioService registro;

    private ModuloSoporte() {
        JpaPermisosSoporteRepository permisos = new JpaPermisosSoporteRepository();
        JpaUsuarioSoporteRepository usuarios = new JpaUsuarioSoporteRepository(new UsuarioRepository());
        autorizacion = new AutorizacionSoporte(permisos);
        creacion = new CreacionTicketService(new JpaCreacionTicketRepository(), usuarios, autorizacion);
        asignacion = new AsignacionService(new JpaAsignacionRepository(), permisos, autorizacion);
        resolucion = new ResolucionService(new JpaResolucionRepository(), autorizacion);
        clasificacion = new ClasificacionService(new JpaClasificacionRepository(),
                new JpaCategoriaRepository(), autorizacion);
        comentarios = new ComentarioService(new JpaComentarioRepository(), autorizacion);
        historial = new HistorialService(new JpaHistorialRepository());
        consulta = new ConsultaTicketService(new JpaConsultaTicketRepository(), autorizacion);
        registro = new RegistroUsuarioService(usuarios, autorizacion);
    }

    public static ModuloSoporte conJpa() {
        return new ModuloSoporte();
    }

    public PaginaSoporteController paginaController() { return new PaginaSoporteController(autorizacion); }
    public TicketController ticketController() { return new TicketController(creacion, consulta); }
    public AsignacionController asignacionController() { return new AsignacionController(asignacion); }
    public ResolucionController resolucionController() { return new ResolucionController(resolucion); }
    public ClasificacionController clasificacionController() { return new ClasificacionController(clasificacion); }
    public ComentarioController comentarioController() { return new ComentarioController(comentarios, historial); }
    public UsuarioController usuarioController() { return new UsuarioController(registro); }

    public CreacionTicketService creacion() { return creacion; }
    public AsignacionService asignacion() { return asignacion; }
    public ResolucionService resolucion() { return resolucion; }
    public ClasificacionService clasificacion() { return clasificacion; }
    public ComentarioService comentarios() { return comentarios; }
    public HistorialService historial() { return historial; }
    public ConsultaTicketService consulta() { return consulta; }
}
