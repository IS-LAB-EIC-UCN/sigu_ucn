package cl.ucn.app.service;

import cl.ucn.app.model.Rol;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Inicio de sesión del módulo (RF3, RN3): cuentas con hash PBKDF2 y cuentas de los
 * scripts de datos, que conservan el formato anterior.
 *
 * UsuarioRepository es una clase del proyecto base, no una interfaz. Se usa un doble
 * escrito a mano porque Mockito no puede simular clases concretas en JDK recientes.
 */
class AuthServiceTest {

    private static final String CORREO = "ana.rojas@alumnos.ucn.cl";

    private final UsuarioRepoFalso repositorio = new UsuarioRepoFalso();
    private final AuthService servicio = new AuthService(repositorio);

    @Test
    void autenticaUnaCuentaConHashYQuitaLosEspaciosDelCorreo() {
        Usuario usuario = repositorio.agregar(ClaveService.generar("tutor1234"), true);

        assertSame(usuario, servicio.autenticar("  " + CORREO + " ", "tutor1234"));
    }

    @Test
    void rechazaUnaContrasenaIncorrecta() {
        repositorio.agregar(ClaveService.generar("tutor1234"), true);

        assertNull(servicio.autenticar(CORREO, "otra-clave"));
    }

    @Test
    void rechazaUnaCuentaInactiva() {
        repositorio.agregar(ClaveService.generar("tutor1234"), false);

        assertNull(servicio.autenticar(CORREO, "tutor1234"));
    }

    @Test
    void rechazaUnCorreoInexistente() {
        assertNull(servicio.autenticar("nadie@alumnos.ucn.cl", "tutor1234"));
    }

    @Test
    void aceptaLasCuentasDeLosScriptsDeDatosEnElFormatoAnterior() {
        Usuario usuario = repositorio.agregar("tutor123", true);

        assertSame(usuario, servicio.autenticar(CORREO, "tutor123"));
    }

    @Test
    void noConsultaElRepositorioSinCredenciales() {
        assertNull(servicio.autenticar(CORREO, null));
        assertNull(servicio.autenticar(null, "tutor1234"));
        assertEquals(0, repositorio.consultas);
    }

    private static final class UsuarioRepoFalso extends UsuarioRepository {
        private final Map<String, Usuario> usuarios = new HashMap<>();
        private int consultas;

        Usuario agregar(String password, boolean activo) {
            Usuario usuario = new Usuario("Ana Rojas", CORREO, password, activo, new Rol("ESTUDIANTE"));
            usuarios.put(CORREO, usuario);
            return usuario;
        }

        @Override
        public Usuario findByCorreo(String correo) {
            consultas++;
            return usuarios.get(correo);
        }
    }
}
