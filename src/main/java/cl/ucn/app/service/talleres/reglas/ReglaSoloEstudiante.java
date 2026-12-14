package cl.ucn.app.service.talleres.reglas;

import cl.ucn.app.exception.ReglaNegocioException;
import cl.ucn.app.model.Rol;

/**
 * Regla de negocio: solo los usuarios con rol ESTUDIANTE pueden inscribirse en un taller.
 * Ni docentes ni administradores pueden inscribirse como participantes.
 */
public class ReglaSoloEstudiante implements ReglaInscripcion {

    private static final String ROL_ESTUDIANTE = "ESTUDIANTE";

    @Override
    public void validar(SolicitudInscripcion solicitud) {
        Rol rol = solicitud.participante() == null ? null : solicitud.participante().getRol();
        if (rol == null || !ROL_ESTUDIANTE.equals(rol.getNombre())) {
            throw new ReglaNegocioException("Solo los estudiantes pueden inscribirse en talleres.");
        }
    }
}
