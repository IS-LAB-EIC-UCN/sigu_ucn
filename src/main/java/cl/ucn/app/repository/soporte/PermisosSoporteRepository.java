package cl.ucn.app.repository.soporte;

public interface PermisosSoporteRepository {
    boolean esAdministrador(Long usuarioId);

    boolean esTecnico(Long usuarioId);
}
