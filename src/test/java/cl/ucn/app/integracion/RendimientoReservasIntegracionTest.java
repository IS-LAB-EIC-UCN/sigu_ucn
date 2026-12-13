package cl.ucn.app.integracion;

import cl.ucn.app.model.Reserva;
import cl.ucn.app.repository.JpaReservaRepository;
import cl.ucn.app.repository.ReservaRepository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Rendimiento: consultas con 500 reservas")
class RendimientoReservasIntegracionTest extends IntegracionPostgresBase {

    private final ReservaRepository reservaRepository =
            new JpaReservaRepository();

    private static final int CANTIDAD_RESERVAS = 500;
    private static final double LIMITE_MS = 2000.0;

    @Test
    @DisplayName("RNF-05: consultar 500 reservas en menos de 2 segundos")
    void consultar500ReservasEnMenosDeDosSegundos() throws Exception {

        // ARRANGE: preparar 500 reservas sin conflictos de horario
        for (int i = 0; i < CANTIDAD_RESERVAS; i++) {
            insertarReserva(
                    "APROBADA",
                    fecha.plusDays(i),
                    LocalTime.of(9, 0),
                    LocalTime.of(10, 0),
                    estudianteId,
                    null
            );
        }

        long cantidad = contar(
                "SELECT COUNT(*) FROM reservas WHERE espacio_id = ?",
                salaId
        );

        assertEquals(CANTIDAD_RESERVAS, cantidad);

        // Inicialización previa de Hibernate
        reservaRepository.buscarPorUsuario(
                estudianteId, salaId, null, null
        );

        // ACT: medir consulta del historial personal
        long inicio = System.nanoTime();

        List<Reserva> reservas = reservaRepository.buscarPorUsuario(
                estudianteId, salaId, null, null
        );

        long fin = System.nanoTime();

        double tiempoMs = (fin - inicio) / 1_000_000.0;

        // ASSERT: comprobar cantidad y tiempo de respuesta
        assertEquals(CANTIDAD_RESERVAS, reservas.size());

        System.out.println("----------------------------------------");
        System.out.println("PRUEBA DE RENDIMIENTO RNF-05");
        System.out.println("Reservas consultadas: " + reservas.size());
        System.out.printf("Tiempo de respuesta: %.2f ms%n", tiempoMs);
        System.out.println("Limite permitido: 2000 ms");
        System.out.println("----------------------------------------");

        assertTrue(
                tiempoMs < LIMITE_MS,
                "La consulta superó los 2 segundos permitidos."
        );
    }
}