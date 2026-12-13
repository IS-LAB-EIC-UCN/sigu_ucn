package cl.ucn.app.service;

import cl.ucn.app.config.JpaTransaccion;
import cl.ucn.app.dto.RegistroForm;
import cl.ucn.app.model.Estudiante;
import cl.ucn.app.model.Rol;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.repository.RegistroRepository;
import jakarta.persistence.OptimisticLockException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class RegistroService {

    private static final Duration VIGENCIA_CODIGO = Duration.ofMinutes(15);

    private final RegistroRepository registroRepository;
    private final Clock reloj;
    private final Map<Long, Activacion> activaciones = new ConcurrentHashMap<>();

    private record Activacion(String codigo, Instant vencimiento) {
    }

    public RegistroService(RegistroRepository registroRepository) {
        this(registroRepository, Clock.systemUTC());
    }

    RegistroService(RegistroRepository registroRepository, Clock reloj) {
        this.registroRepository = registroRepository;
        this.reloj = reloj;
    }

    public String emitirCodigo(String correo) {
        Estudiante ficha = registroRepository.buscarEstudiante(normalizar(correo))
                .filter(e -> !e.estaRegistrado())
                .orElseThrow(() -> new TutoriaValidacionException("correo", "No hay una ficha pendiente para ese correo."));
        Instant ahora = reloj.instant();
        activaciones.values().removeIf(a -> !a.vencimiento().isAfter(ahora));
        String codigo = UUID.randomUUID().toString();
        activaciones.put(ficha.getId(), new Activacion(codigo, ahora.plus(VIGENCIA_CODIGO)));
        return codigo;
    }

    public void registrar(RegistroForm form) {
        registrar(form, null);
    }

    public void registrar(RegistroForm form, String codigo) {
        String nombre = normalizar(form.nombre());
        String correo = normalizar(form.correo()).toLowerCase(Locale.ROOT);
        String carrera = normalizar(form.carrera());

        if (nombre.length() > 100 || correo.length() > 120 || carrera.length() > 120) {
            throw new TutoriaValidacionException(null, "El nombre admite 100 caracteres y el correo y la carrera, 120.");
        }
        if (nombre.isBlank()) {
            throw new TutoriaValidacionException("nombre", "El nombre es obligatorio.");
        }
        if (!correo.matches("^[A-Za-z0-9._%+-]+@alumnos\\.ucn\\.cl$")) {
            throw new TutoriaValidacionException("correo", "Usa un correo @alumnos.ucn.cl.");
        }
        if (carrera.isBlank()) {
            throw new TutoriaValidacionException("carrera", "La carrera es obligatoria.");
        }
        int semestre = parsearSemestre(form.semestre());
        if (form.password() == null || form.password().isBlank() || form.password().length() < 8) {
            throw new TutoriaValidacionException("password", "La contraseña debe tener al menos 8 caracteres.");
        }
        if (!form.password().equals(form.confirmacion())) {
            throw new TutoriaValidacionException("confirmacion", "Las contraseñas no coinciden.");
        }
        if (registroRepository.existeUsuarioConCorreo(correo)) {
            throw new TutoriaValidacionException("correo", "El correo ya está registrado.");
        }

        Estudiante estudiante = registroRepository.buscarEstudiante(correo)
                .orElseGet(() -> new Estudiante(correo, nombre, carrera, semestre));
        String recibido = normalizar(codigo);
        if (estudiante.getId() == null) {
            if (!recibido.isEmpty()) {
                throw new TutoriaValidacionException("codigo", "El código no corresponde al correo ingresado.");
            }
            guardar(estudiante, correo, form.password());
            return;
        }

        // El código se consume solo si la transacción se confirma.
        activaciones.compute(estudiante.getId(), (id, activacion) -> {
            if (estudiante.estaRegistrado() || activacion == null || !activacion.vencimiento().isAfter(reloj.instant())
                    || !activacion.codigo().equals(recibido)) {
                throw new TutoriaValidacionException("codigo",
                        "Para vincular tu ficha académica solicita un código vigente al administrador.");
            }
            guardar(estudiante, correo, form.password());
            return null;
        });
    }

    private void guardar(Estudiante estudiante, String correo, String password) {
        Rol rol = registroRepository.buscarRol("ESTUDIANTE");
        if (rol == null) {
            throw new IllegalStateException("No existe el rol ESTUDIANTE.");
        }

        Usuario usuario = new Usuario(estudiante.getNombre(), correo, ClaveService.generar(password), true, rol);
        try {
            registroRepository.guardar(usuario, estudiante);
        } catch (RuntimeException e) {
            if (e instanceof OptimisticLockException || JpaTransaccion.esViolacionDeUnicidad(e)) {
                throw new TutoriaValidacionException("correo", "El correo ya está registrado.");
            }
            throw e;
        }
    }

    private int parsearSemestre(String valor) {
        try {
            int semestre = Integer.parseInt(valor == null ? "" : valor.trim());
            if (semestre < 1 || semestre > 12) {
                throw new NumberFormatException();
            }
            return semestre;
        } catch (NumberFormatException e) {
            throw new TutoriaValidacionException("semestre", "El semestre debe estar entre 1 y 12.");
        }
    }

    private String normalizar(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
