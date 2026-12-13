package cl.ucn.app.integracion;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Base de las pruebas de integración del módulo de reservas (Grupo 1).
 *
 * <p>Se ejecutan contra el PostgreSQL real del proyecto ({@code docker compose up -d}),
 * con la misma configuración de {@code persistence.xml}. Si la base no está disponible,
 * las pruebas se omiten en lugar de fallar, para que {@code mvn test} funcione en
 * cualquier equipo.</p>
 *
 * <p>Cada prueba trabaja sobre una sala creada solo para ella y en fechas lejanas,
 * y al terminar borra todo lo que creó, sin tocar los datos de demostración.</p>
 */
@Tag("integracion")
abstract class IntegracionPostgresBase {

    // Mismos valores que src/main/resources/META-INF/persistence.xml
    private static final String URL = "jdbc:postgresql://localhost:5432/sigu_ucn";
    private static final String USUARIO_BD = "postgres";
    private static final String CLAVE_BD = "postgres";

    protected static final String CORREO_ESTUDIANTE = "estudiante@sigu.cl";
    protected static final String CORREO_DOCENTE = "docente@sigu.cl";

    protected Long salaId;
    protected Long estudianteId;
    protected Long docenteId;
    /** Fecha futura lejana: nunca choca con los datos de demostración ni con "fechas pasadas". */
    protected LocalDate fecha;

    @BeforeAll
    static void verificarBaseDeDatos() {
        boolean disponible;
        DriverManager.setLoginTimeout(3);
        try (Connection c = conexion()) {
            disponible = c.isValid(3);
        } catch (SQLException e) {
            disponible = false;
        }
        assumeTrue(disponible,
                "PostgreSQL no está disponible en localhost:5432. Ejecute 'docker compose up -d' para correr las pruebas de integración.");

        assertTrue(existeColumna("reservas", "fecha_creacion"),
                "La base no tiene los scripts del módulo de reservas. Ejecute 'docker compose down -v' y luego 'docker compose up -d'.");
    }

    @BeforeEach
    void prepararDatosPropios() throws SQLException {
        estudianteId = idUsuario(CORREO_ESTUDIANTE);
        docenteId = idUsuario(CORREO_DOCENTE);
        salaId = insertarYObtenerId(
                "INSERT INTO espacios (nombre, tipo, capacidad, disponible, ubicacion) VALUES (?, 'SALA_CLASES', 30, TRUE, 'Pruebas') RETURNING id",
                "Sala IT " + UUID.randomUUID());
        fecha = LocalDate.now().plusYears(30);
    }

    @AfterEach
    void borrarDatosPropios() throws SQLException {
        if (salaId == null) {
            return;
        }
        ejecutar("DELETE FROM reservas WHERE espacio_id = ?", salaId);
        ejecutar("DELETE FROM espacios WHERE id = ?", salaId);
    }

    // ------------------------------------------------------------------
    // Utilidades JDBC: permiten preparar estados y verificar la BD sin pasar por el código probado
    // ------------------------------------------------------------------

    protected static Connection conexion() throws SQLException {
        return DriverManager.getConnection(URL, USUARIO_BD, CLAVE_BD);
    }

    /** Inserta una reserva directamente en la tabla (para preparar estados como CANCELADA o RECHAZADA). */
    protected Long insertarReserva(String estado, LocalDate dia, LocalTime inicio, LocalTime fin,
                                   Long usuarioId, String motivoRechazo) throws SQLException {
        return insertarYObtenerId(
                "INSERT INTO reservas (fecha_reserva, hora_inicio, hora_fin, estado, usuario_id, espacio_id, motivo, motivo_rechazo) "
                        + "VALUES (?, ?, ?, ?, ?, ?, 'Prueba de integración', ?) RETURNING id",
                java.sql.Date.valueOf(dia), java.sql.Time.valueOf(inicio), java.sql.Time.valueOf(fin),
                estado, usuarioId, salaId, motivoRechazo);
    }

    protected String consultarTexto(String sql, Object... parametros) throws SQLException {
        try (Connection c = conexion(); PreparedStatement ps = preparar(c, sql, parametros);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getString(1) : null;
        }
    }

    protected long contar(String sql, Object... parametros) throws SQLException {
        try (Connection c = conexion(); PreparedStatement ps = preparar(c, sql, parametros);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }

    protected void ejecutar(String sql, Object... parametros) throws SQLException {
        try (Connection c = conexion(); PreparedStatement ps = preparar(c, sql, parametros)) {
            ps.executeUpdate();
        }
    }

    private Long idUsuario(String correo) throws SQLException {
        String id = consultarTexto("SELECT id FROM usuarios WHERE correo = ?", correo);
        assumeTrue(id != null, "No existe el usuario de prueba " + correo + " (revise 02_seed.sql).");
        return Long.valueOf(id);
    }

    private Long insertarYObtenerId(String sql, Object... parametros) throws SQLException {
        try (Connection c = conexion(); PreparedStatement ps = preparar(c, sql, parametros);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private static boolean existeColumna(String tabla, String columna) {
        try (Connection c = conexion(); PreparedStatement ps = preparar(c,
                "SELECT COUNT(*) FROM information_schema.columns WHERE table_name = ? AND column_name = ?",
                tabla, columna); ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1) > 0;
        } catch (SQLException e) {
            return false;
        }
    }

    private static PreparedStatement preparar(Connection c, String sql, Object... parametros) throws SQLException {
        PreparedStatement ps = c.prepareStatement(sql);
        for (int i = 0; i < parametros.length; i++) {
            ps.setObject(i + 1, parametros[i]);
        }
        return ps;
    }
}
