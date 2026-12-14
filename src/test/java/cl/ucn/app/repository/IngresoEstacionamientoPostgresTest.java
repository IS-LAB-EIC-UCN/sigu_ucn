
package cl.ucn.app.repository;

import cl.ucn.app.model.OcupacionEstacionamiento;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.service.EstacionamientoService;
import cl.ucn.app.service.HistorialEstacionamientoService;
import cl.ucn.app.service.IngresoEstacionamientoService;
import cl.ucn.app.service.ReservaEstacionamientoService;
import cl.ucn.app.service.SalidaEstacionamientoService;
import cl.ucn.app.service.VehiculoService;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.time.*;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(
        named = "SIGU_HU06_TEST_URL", matches = ".+")
class IngresoEstacionamientoPostgresTest {

    private static final Long ENCARGADO = 4L;

    private static final LocalDateTime AHORA =
            LocalDateTime.of(2030, 1, 15, 10, 0);

    private static final ZoneId ZONA =
            ZoneId.of("America/Santiago");

    private static final Clock RELOJ =
            Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);

    private Connection connection;
    private EntityManagerFactory factory;
    private IngresoEstacionamientoService service;
    private String schema;

    @BeforeEach
    void preparar() throws Exception {

        String url = System.getenv("SIGU_HU06_TEST_URL");

        String user = System.getenv()
                .getOrDefault("SIGU_HU06_TEST_USER", "postgres");

        String password = System.getenv()
                .getOrDefault("SIGU_HU06_TEST_PASSWORD", "postgres");

        connection = DriverManager.getConnection(url, user, password);

        try (var statement = connection.createStatement();
             var result = statement.executeQuery("SELECT current_database()")) {

            assertTrue(result.next());

            assertEquals("sigu_hu06_test", result.getString(1),
                    "Usar una base aislada de pruebas.");
        }

        ejecutar("CREATE EXTENSION IF NOT EXISTS btree_gist WITH SCHEMA public");

        schema = "hu06_" + UUID.randomUUID()
                .toString().replace("-", "");

        ejecutar("CREATE SCHEMA " + schema);
        ejecutar("SET search_path TO " + schema + ", public");

        ejecutar(Files.readString(Path.of("db/init/01_scheme.sql")));
        ejecutar(Files.readString(Path.of("db/init/02_seed.sql")));

        try (var migrations = Files.list(
                Path.of("db/migrations/grupo-9"))) {

            for (Path migration : migrations
                    .filter(p -> p.toString().endsWith(".sql"))
                    .sorted().toList()) {

                ejecutar(Files.readString(migration));
            }
        }

        ejecutar(
                "INSERT INTO usuarios(nombre, correo, password, activo, rol_id) "
                + "SELECT 'Encargado', 'encargado@test.local', 'test', true, id FROM roles "
                + "WHERE nombre = 'ENCARGADO_ESTACIONAMIENTO'; "
                + "INSERT INTO vehiculos(patente, usuario_id) VALUES "
                + "('ABCD12',3), ('EFGH34',3), ('IJKL56',2); "
                + "INSERT INTO estacionamientos(codigo, habilitado, tipo) VALUES "
                + "('C01',true,'COMUN'), ('C02',true,'COMUN'), "
                + "('D01',true,'DOCENTES'), ('C03',false,'COMUN')"
        );

        factory = Persistence.createEntityManagerFactory("siguPU", Map.of(
                "jakarta.persistence.jdbc.url",
                url + (url.contains("?") ? "&" : "?")
                        + "currentSchema=" + schema + ",public",
                "jakarta.persistence.jdbc.user", user,
                "jakarta.persistence.jdbc.password", password,
                "hibernate.default_schema", schema,
                "hibernate.show_sql", "false"));

        service = new IngresoEstacionamientoService(
                new OcupacionEstacionamientoRepository(
                        factory::createEntityManager), RELOJ);
    }

    @AfterEach
    void cerrar() throws Exception {

        try {
            if (factory != null) factory.close();

        } finally {
            if (connection != null) {
                try (Connection c = connection) {
                    if (schema != null) {
                        ejecutar("ROLLBACK");
                        ejecutar("DROP SCHEMA " + schema + " CASCADE");
                    }
                }
            }
        }
    }

    @Test
    void registraReservaVigenteYGuardaDatosReales() throws Exception {

        reserva(1, 1, AHORA, AHORA.plusHours(1), "APROBADA");

        var resultado = service.registrarIngreso(
                ENCARGADO, " abcd12 ", null);

        assertEquals("C01", resultado.codigoEstacionamiento());
        assertEquals(AHORA, resultado.fechaHoraIngreso());
        assertFalse(resultado.excepcional());

        try (var em = factory.createEntityManager()) {

            var ocupacion = em.find(
                    OcupacionEstacionamiento.class, resultado.id());

            assertTrue(ocupacion.estaActiva());
            assertNull(ocupacion.getFechaHoraSalida());
            assertNotNull(ocupacion.getReserva());
            assertNull(ocupacion.getAutorizacion());
            assertEquals(ENCARGADO, ocupacion.getRegistradoPor().getId());
        }

        assertEquals(1, activas());
    }

    @Test
    void usaUnaReservaNuevaDesdeElRegistroDelVehiculoHastaElHistorial() {
        long propietario = 3L;
        var reservas = new ReservaEstacionamientoRepository(factory::createEntityManager);
        var espacios = new EstacionamientoRepository(factory::createEntityManager);
        var vehiculos = new VehiculoRepository(factory::createEntityManager);
        var ocupaciones = new OcupacionEstacionamientoRepository(factory::createEntityManager);
        var usuarios = new UsuarioRepository() {
            @Override
            public Usuario findById(Long id) {
                return reservas.findUsuarioConRol(id);
            }
        };

        var vehiculo = new VehiculoService(vehiculos, usuarios).registrarVehiculo(" mnop78 ", propietario);
        var servicioReservas = new ReservaEstacionamientoService(reservas, usuarios, vehiculos, espacios, RELOJ);
        var inicio = AHORA.plusMinutes(10);
        var fin = inicio.plusHours(1);
        var espacio = servicioReservas.consultarDisponibilidad(propietario, vehiculo.getId(), inicio, fin)
                .stream().filter(disponible -> "C01".equals(disponible.codigo())).findFirst().orElseThrow();
        var reserva = servicioReservas.registrarReserva(propietario, vehiculo.getId(), espacio.id(), inicio, fin);
        assertEquals("APROBADA", reserva.getEstado());

        var relojIngreso = Clock.offset(RELOJ, Duration.ofMinutes(15));
        var ingreso = new IngresoEstacionamientoService(ocupaciones, relojIngreso)
                .registrarIngreso(ENCARGADO, vehiculo.getPatente(), null);
        assertEquals("C01", ingreso.codigoEstacionamiento());
        assertEquals(AHORA.plusMinutes(15), ingreso.fechaHoraIngreso());
        assertFalse(ingreso.excepcional());

        var relojSalida = Clock.offset(relojIngreso, Duration.ofMinutes(40));
        var salida = new SalidaEstacionamientoService(ocupaciones, relojSalida)
                .registrarSalida(ENCARGADO, vehiculo.getPatente());
        assertEquals(ingreso.id(), salida.id());
        assertEquals(40, salida.minutosUso());

        var historial = new HistorialEstacionamientoService(reservas, ocupaciones, relojSalida)
                .consultar(propietario, null, vehiculo.getPatente(), inicio.toLocalDate(), inicio.toLocalDate());
        assertEquals(1, historial.reservas().size());
        var reservaEnHistorial = historial.reservas().getFirst();
        assertEquals(reserva.getId(), reservaEnHistorial.id());
        assertEquals("APROBADA", reservaEnHistorial.estado());
        assertEquals(1, historial.ocupaciones().size());
        var ocupacionEnHistorial = historial.ocupaciones().getFirst();
        assertEquals(ingreso.id(), ocupacionEnHistorial.id());
        assertEquals(AHORA.plusMinutes(55), ocupacionEnHistorial.salida());
        assertEquals(40, ocupacionEnHistorial.minutosUso());
        assertFalse(ocupacionEnHistorial.activa());
    }

    @ParameterizedTest
    @ValueSource(strings = {"PENDIENTE", "CANCELADA", "RECHAZADA"})
    void rechazaReservaSinAprobacion(String estado) throws Exception {

        reserva(1, 1, AHORA.minusMinutes(1),
                AHORA.plusHours(1), estado);

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarIngreso(ENCARGADO, "ABCD12", null));

        assertEquals(0, activas());
    }

    @Test
    void rechazaLaReservaEnElInstanteDeVencimiento() throws Exception {

        reserva(1, 1, AHORA.minusHours(1), AHORA, "APROBADA");

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarIngreso(ENCARGADO, "ABCD12", null));

        assertEquals(0, activas());
    }

    @Test
    void rechazaReservaFutura() throws Exception {

        reserva(1, 1, AHORA.plusMinutes(1),
                AHORA.plusHours(1), "APROBADA");

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarIngreso(ENCARGADO, "ABCD12", null));

        assertEquals(0, activas());
    }

    @Test
    void ingresoSinReservaRequiereAutorizacionPersistida()
            throws Exception {

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarIngreso(ENCARGADO, "ABCD12", null));

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarIngreso(ENCARGADO, "ABCD12", 999L));

        var autorizacion = service.autorizarIngreso(
                ENCARGADO, "ABCD12", "C01", "Visita autorizada");

        assertEquals(AHORA.plusMinutes(30), autorizacion.vencimiento());

        var resultado = service.registrarIngreso(
                ENCARGADO, "ABCD12", autorizacion.id());

        assertTrue(resultado.excepcional());

        try (var em = factory.createEntityManager()) {

            var ocupacion = em.find(
                    OcupacionEstacionamiento.class, resultado.id());

            assertNull(ocupacion.getReserva());

            assertEquals(autorizacion.id(),
                    ocupacion.getAutorizacion().getId());

            assertEquals("Visita autorizada",
                    ocupacion.getAutorizacion().getMotivo());

            assertEquals(ENCARGADO,
                    ocupacion.getAutorizacion().getAutorizadoPor().getId());
        }

        assertEquals(1, activas());

        ejecutar("UPDATE ocupaciones_estacionamiento "
                + "SET fecha_hora_salida = fecha_hora_ingreso");

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarIngreso(
                        ENCARGADO, "ABCD12", autorizacion.id()));

        assertEquals(0, activas());
    }

    @Test
    void rechazaAutorizacionVencidaYDeOtraPatente() throws Exception {

        var autorizacion = service.autorizarIngreso(
                ENCARGADO, "ABCD12", "C01", "Visita");

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarIngreso(
                        ENCARGADO, "EFGH34", autorizacion.id()));

        var despues = new IngresoEstacionamientoService(
                new OcupacionEstacionamientoRepository(
                        factory::createEntityManager),
                Clock.offset(RELOJ, Duration.ofMinutes(30)));

        assertThrows(IllegalArgumentException.class,
                () -> despues.registrarIngreso(
                        ENCARGADO, "ABCD12", autorizacion.id()));

        assertEquals(0, activas());
    }

    @Test
    void rechazaAutorizacionSiHayReservaPendienteDeOtroVehiculo()
            throws Exception {

        reserva(2, 1, AHORA, AHORA.plusHours(1), "PENDIENTE");

        assertThrows(IllegalArgumentException.class,
                () -> service.autorizarIngreso(
                        ENCARGADO, "ABCD12", "C01", "Visita"));

        assertEquals(0, activas());
    }

    @Test
    void revalidaConflictoQueAparecioDespuesDeAutorizar()
            throws Exception {

        var autorizacion = service.autorizarIngreso(
                ENCARGADO, "ABCD12", "C01", "Visita");

        reserva(2, 1, AHORA, AHORA.plusHours(1), "APROBADA");

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarIngreso(
                        ENCARGADO, "ABCD12", autorizacion.id()));

        assertEquals(0, activas());
    }

    @Test
    void validaPermisosYEspacioHabilitado() throws Exception {

        assertThrows(
                IngresoEstacionamientoService.AccesoDenegadoException.class,
                () -> service.verificarEncargado(1L));

        assertThrows(
                IngresoEstacionamientoService.AccesoDenegadoException.class,
                () -> service.autorizarIngreso(
                        3L, "ABCD12", "C01", "Visita"));

        assertThrows(IllegalArgumentException.class,
                () -> service.autorizarIngreso(
                        ENCARGADO, "ABCD12", "D01", "Visita"));

        assertThrows(IllegalArgumentException.class,
                () -> service.autorizarIngreso(
                        ENCARGADO, "ABCD12", "C03", "Visita"));

        ejecutar("UPDATE usuarios SET activo=false WHERE id=4");

        assertThrows(
                IngresoEstacionamientoService.AccesoDenegadoException.class,
                () -> service.registrarIngreso(
                        ENCARGADO, "ABCD12", null));

        assertEquals(0, activas());
    }

    @Test
    void reservaVigenteTambienExigeEspacioHabilitadoYPermisosDelPropietario()
            throws Exception {

        reserva(1, 4, AHORA, AHORA.plusHours(1), "APROBADA");

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarIngreso(ENCARGADO, "ABCD12", null));

        reserva(2, 3, AHORA, AHORA.plusHours(1), "APROBADA");

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarIngreso(ENCARGADO, "EFGH34", null));

        assertEquals(0, activas());
    }

    @Test
    void ocupacionNoVenceJuntoConReservaYBloqueaNuevoIngresoYDeshabilitacion()
            throws Exception {

        reserva(1, 1, AHORA.minusMinutes(1),
                AHORA.plusMinutes(1), "APROBADA");

        service.registrarIngreso(ENCARGADO, "ABCD12", null);

        reserva(2, 1, AHORA.plusMinutes(1),
                AHORA.plusHours(1), "APROBADA");

        var relojPosterior = Clock.offset(RELOJ, Duration.ofMinutes(2));

        var despues = new IngresoEstacionamientoService(
                new OcupacionEstacionamientoRepository(
                        factory::createEntityManager), relojPosterior);

        assertThrows(IllegalArgumentException.class,
                () -> despues.registrarIngreso(ENCARGADO, "EFGH34", null));

        assertEquals(1, activas());

        var admin = new EstacionamientoService(
                new EstacionamientoRepository(factory::createEntityManager),
                new ReservaEstacionamientoRepository(factory::createEntityManager),
                Clock.offset(RELOJ, Duration.ofHours(2)));

        assertThrows(IllegalArgumentException.class,
                () -> admin.cambiarHabilitacion(1L, 1L, "false"));
    }

    @Test
    void rechazaDuplicadoInclusoSiSeEnviaOtroEspacio() throws Exception {

        var a = service.autorizarIngreso(
                ENCARGADO, "ABCD12", "C01", "Visita");

        var b = service.autorizarIngreso(
                ENCARGADO, "ABCD12", "C02", "Visita");

        service.registrarIngreso(ENCARGADO, "ABCD12", a.id());

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarIngreso(
                        ENCARGADO, "ABCD12", a.id()));

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarIngreso(
                        ENCARGADO, "ABCD12", b.id()));

        assertEquals(1, activas());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void soloUnIngresoConcurrenteConfirma(boolean mismoEspacio)
            throws Exception {

        var a = service.autorizarIngreso(
                ENCARGADO, "ABCD12", "C01", "Visita A");

        String patenteB = mismoEspacio ? "EFGH34" : "ABCD12";

        var b = service.autorizarIngreso(
                ENCARGADO, patenteB,
                mismoEspacio ? "C01" : "C02", "Visita B");

        CyclicBarrier barrier = new CyclicBarrier(2);

        try (var executor = Executors.newFixedThreadPool(2)) {

            Future<Boolean> primera = executor.submit(
                    () -> intentar(barrier, "ABCD12", a.id()));

            Future<Boolean> segunda = executor.submit(
                    () -> intentar(barrier, patenteB, b.id()));

            assertNotEquals(
                    primera.get(20, TimeUnit.SECONDS),
                    segunda.get(20, TimeUnit.SECONDS));
        }

        assertEquals(1, activas());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void restriccionSqlImpideDuplicadosAunqueNoSeUseElServicio(
            boolean mismoEspacio) throws Exception {

        var a = service.autorizarIngreso(
                ENCARGADO, "ABCD12", "C01", "Visita A");

        var b = service.autorizarIngreso(
                ENCARGADO,
                mismoEspacio ? "EFGH34" : "ABCD12",
                mismoEspacio ? "C01" : "C02", "Visita B");

        service.registrarIngreso(ENCARGADO, "ABCD12", a.id());

        String sql = "INSERT INTO ocupaciones_estacionamiento"
                + "(vehiculo_id,estacionamiento_id,registrado_por,"
                + "autorizacion_id,fecha_hora_ingreso) VALUES ("
                + (mismoEspacio ? "2,1," : "1,2,")
                + "4," + b.id() + ", TIMESTAMP '2030-01-15 10:00:00')";

        SQLException error = assertThrows(
                SQLException.class, () -> ejecutar(sql));

        assertEquals("23505", error.getSQLState());
        assertEquals(1, activas());
    }

    private boolean intentar(
            CyclicBarrier barrier,
            String patente,
            Long autorizacionId) throws Exception {

        barrier.await(10, TimeUnit.SECONDS);

        try {
            service.registrarIngreso(
                    ENCARGADO, patente, autorizacionId);
            return true;

        } catch (IllegalArgumentException error) {

            assertTrue(error.getMessage().contains("ocupado")
                    || error.getMessage().contains("ingreso activo"));

            return false;
        }
    }

    private void reserva(
            int vehiculo,
            int espacio,
            LocalDateTime inicio,
            LocalDateTime fin,
            String estado) throws SQLException {

        try (var ps = connection.prepareStatement(
                "INSERT INTO reservas_estacionamiento"
                + "(vehiculo_id,estacionamiento_id,usuario_id,"
                + "fecha_hora_inicio,fecha_hora_fin,estado) "
                + "VALUES (?,?,?,?,?,?)")) {

            ps.setInt(1, vehiculo);
            ps.setInt(2, espacio);
            ps.setInt(3, vehiculo == 3 ? 2 : 3);
            ps.setObject(4, inicio);
            ps.setObject(5, fin);
            ps.setString(6, estado);

            ps.executeUpdate();
        }
    }

    private long activas() throws SQLException {

        try (var s = connection.createStatement();
             var r = s.executeQuery(
                     "SELECT count(*) FROM ocupaciones_estacionamiento "
                     + "WHERE fecha_hora_salida IS NULL")) {

            assertTrue(r.next());
            return r.getLong(1);
        }
    }

    private void ejecutar(String sql) throws SQLException {
        try (var s = connection.createStatement()) {
            s.execute(sql);
        }
    }
}
