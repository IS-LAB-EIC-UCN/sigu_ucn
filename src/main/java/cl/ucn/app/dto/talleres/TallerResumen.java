package cl.ucn.app.dto.talleres;

import cl.ucn.app.model.talleres.EstadoTaller;
import cl.ucn.app.model.talleres.Taller;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Datos de un taller listos para mostrar en una vista, incluyendo inscritos,
 * lista de espera, estado y docente asignado. Se construye directamente desde JPQL.
 */
public record TallerResumen(
        Long id,
        String nombre,
        String categoria,
        LocalDate fecha,
        LocalTime horaInicio,
        LocalTime horaFin,
        String lugar,
        Integer cupoMaximo,
        Long inscritos,
        Long enEspera,
        Long docenteId,
        String docenteNombre,
        EstadoTaller estado
) {
    public boolean estaCancelado() {
        return estado == EstadoTaller.CANCELADO;
    }
    public boolean esSinLimiteCupo() {
        return cupoMaximo == null;
    }

    public long cuposDisponibles() {
        if (cupoMaximo == null) {
            return Long.MAX_VALUE;
        }
        return Math.max(0, cupoMaximo - inscritos);
    }

    public boolean estaLleno() {
        return cupoMaximo != null && cuposDisponibles() == 0;
    }

    public boolean tieneDocente() {
        return docenteId != null;
    }

    public boolean faltaDocenteUrgente(LocalDate hoy) {
        return docenteId == null && fecha != null
                && !fecha.isAfter(hoy.plusDays(Taller.DIAS_LIMITE_SIN_DOCENTE));
    }
}
