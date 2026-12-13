package cl.ucn.app.dto;

import cl.ucn.app.model.EstadoTutoria;
import cl.ucn.app.model.ModalidadTutoria;
import cl.ucn.app.model.Tutoria;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public record TutoriaDetalle(Tutoria tutoria, long inscritos) {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    public Long id() {
        return tutoria.getId();
    }

    public String asignaturaTexto() {
        return tutoria.getAsignatura().getCodigo() + " - " + tutoria.getAsignatura().getNombre();
    }

    public String tutorNombre() {
        return tutoria.getTutor().getEstudiante().getNombre();
    }

    public String fechaTexto() {
        return tutoria.getInicio().format(FECHA);
    }

    public String horarioTexto() {
        return tutoria.getInicio().format(HORA) + " - " + tutoria.getFin().format(HORA);
    }

    public String modalidadTexto() {
        if (tutoria.getModalidad() == ModalidadTutoria.ONLINE) {
            return "Online";
        }
        return "Presencial (" + tutoria.getSala() + ")";
    }

    public boolean cancelable(LocalDateTime ahora) {
        return tutoria.getEstado() == EstadoTutoria.PUBLICADA && tutoria.getInicio().isAfter(ahora);
    }

    public boolean finalizada(LocalDateTime ahora) {
        return !tutoria.getFin().isAfter(ahora);
    }

    public boolean finalizadaSinInscritos(LocalDateTime ahora) {
        return tutoria.getEstado() == EstadoTutoria.PUBLICADA && finalizada(ahora) && inscritos == 0;
    }

    public String estadoAgenda(LocalDateTime ahora) {
        if (finalizadaSinInscritos(ahora)) {
            return "Finalizada sin inscritos";
        }
        return switch (tutoria.getEstado()) {
            case CANCELADA -> "Cancelada";
            case REALIZADA -> "Realizada";
            case PUBLICADA -> finalizada(ahora) ? "Asistencia pendiente"
                    : cancelable(ahora) ? "Publicada" : "En curso";
        };
    }

    public int capacidad() {
        return tutoria.getCapacidad();
    }

    public long cuposDisponibles() {
        return Math.max(0, tutoria.getCapacidad() - inscritos);
    }

    public boolean sinCupos() {
        return cuposDisponibles() == 0;
    }
}
