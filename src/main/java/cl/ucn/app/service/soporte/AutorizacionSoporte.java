package cl.ucn.app.service.soporte;

import cl.ucn.app.repository.soporte.PermisosSoporteRepository;

import java.util.Objects;

public class AutorizacionSoporte {
    private final PermisosSoporteRepository permisos;

    public AutorizacionSoporte(PermisosSoporteRepository permisos) {
        this.permisos = Objects.requireNonNull(permisos);
    }

    public boolean esAdministrador(Long usuarioId) {
        return usuarioId != null && permisos.esAdministrador(usuarioId);
    }

    public boolean esTecnico(Long usuarioId) {
        return usuarioId != null && permisos.esTecnico(usuarioId);
    }

    public void exigirAdministrador(Long usuarioId) {
        if (!esAdministrador(usuarioId)) {
            throw new SecurityException("Solo un administrador puede asignar tickets.");
        }
    }

    public void exigirTecnico(Long usuarioId) {
        if (!esTecnico(usuarioId)) {
            throw new SecurityException("Solo un técnico puede realizar esta operación.");
        }
    }
}
