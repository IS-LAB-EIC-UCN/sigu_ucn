package cl.ucn.app.repository.soporte;

import cl.ucn.app.model.Usuario;

/** Lectura de un usuario por id, para asociarlo como solicitante (HU01). */
public interface BuscadorUsuarios {
    Usuario buscarPorId(Long id);
}
