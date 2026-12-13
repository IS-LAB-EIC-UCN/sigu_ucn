package cl.ucn.app.integracion;

import cl.ucn.app.repository.JpaUsuarioRepository;
import cl.ucn.app.security.Pbkdf2PasswordHasher;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.service.AuthService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Integración 5 – Seguridad (RF-02, RNF-01): las contraseñas están cifradas en PostgreSQL
 * y el inicio de sesión las verifica contra la base real, reconociendo el rol.
 */
@DisplayName("Integración: inicio de sesión con contraseñas cifradas")
class AutenticacionIntegracionTest extends IntegracionPostgresBase {

    private final AuthService authService = new AuthService(new JpaUsuarioRepository(), new Pbkdf2PasswordHasher());

    @Test
    @DisplayName("Ninguna contraseña está en texto plano y el login verifica el hash y el rol")
    void elLoginVerificaContrasenasCifradasEnLaBase() throws Exception {
        // RNF-01: los usuarios base de la plataforma (cifrados por 12_usuarios_hash.sql) no tienen
        // la contraseña legible. Se consultan solo estos tres porque otros módulos agregan sus propios usuarios.
        assertEquals(3, contar("SELECT COUNT(*) FROM usuarios WHERE correo IN ('admin@sigu.cl', 'docente@sigu.cl', 'estudiante@sigu.cl') "
                        + "AND password LIKE 'pbkdf2_sha256$%'"),
                "Las contraseñas de los usuarios base deben estar cifradas con PBKDF2");
        assertEquals(0, contar("SELECT COUNT(*) FROM usuarios WHERE password IN ('admin123', 'docente123', 'estudiante123')"),
                "Ninguna contraseña de prueba debe quedar en texto plano");

        Usuario admin = authService.autenticar("admin@sigu.cl", "admin123");
        assertNotNull(admin, "Las credenciales de prueba siguen funcionando");
        assertEquals("ADMIN", admin.getRol().getNombre(), "El login reconoce el rol (RF-02)");

        assertNotNull(authService.autenticar("  ESTUDIANTE@SIGU.CL ", "estudiante123"),
                "El correo no distingue mayúsculas ni espacios");
        assertNull(authService.autenticar("admin@sigu.cl", "otraClave"), "Contraseña incorrecta");
        assertNull(authService.autenticar("noexiste@sigu.cl", "admin123"), "Usuario inexistente");
    }
}
