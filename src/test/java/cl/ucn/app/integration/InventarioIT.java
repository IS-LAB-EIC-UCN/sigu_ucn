package cl.ucn.app.integration;

import cl.ucn.app.config.JPAUtil;
import cl.ucn.app.dto.NuevoProductoDTO;
import cl.ucn.app.dto.NuevoProveedorDTO;
import cl.ucn.app.exception.ReglaNegocioException;
import cl.ucn.app.main.Main;
import cl.ucn.app.model.*;
import cl.ucn.app.repository.*;
import cl.ucn.app.service.*;
import io.javalin.Javalin;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.*;
import org.testcontainers.containers.PostgreSQLContainer;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;

import static org.junit.jupiter.api.Assertions.*;

/** PostgreSQL 16 real, scripts versionados, repositorios JPA y servidor HTTP reales. */
class InventarioIT {
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");
    final JpaProductoRepository productos = new JpaProductoRepository();
    final JpaProveedorRepository proveedores = new JpaProveedorRepository();
    final JpaCategoriaRepository categorias = new JpaCategoriaRepository();
    final JpaMovimientoInventarioRepository movimientos = new JpaMovimientoInventarioRepository();
    final JpaPrestamoRepository prestamos = new JpaPrestamoRepository();
    final InventarioService inventario = new InventarioService(productos, categorias, proveedores);
    final ProveedorService servicioProveedores = new ProveedorService(proveedores);
    final StockService stock = new StockService(productos, movimientos);
    final PrestamoService servicioPrestamos = new PrestamoService(prestamos);
    Long categoriaId;
    Long usuarioId;

    @BeforeAll
    static void iniciar() throws Exception {
        POSTGRES.start();
        try (var conexion = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             var sentencia = conexion.createStatement()) {
            // El driver PostgreSQL interpreta funciones PL/pgSQL completas, sin dividir por ';'.
            sentencia.execute(Files.readString(Path.of("db/init/01_scheme.sql")));
            sentencia.execute(Files.readString(Path.of("db/init/03_proveedores_identificador_normalizado.sql")));
        }
        System.setProperty("jakarta.persistence.jdbc.url", POSTGRES.getJdbcUrl());
        System.setProperty("jakarta.persistence.jdbc.user", POSTGRES.getUsername());
        System.setProperty("jakarta.persistence.jdbc.password", POSTGRES.getPassword());
        System.setProperty("hibernate.show_sql", "false");
        JPAUtil.getEntityManagerFactory(); // validate: no se genera el esquema desde las entidades.
    }

    @AfterAll
    static void cerrar() {
        JPAUtil.shutdown();
        POSTGRES.stop();
        for (String clave : new String[]{"jakarta.persistence.jdbc.url", "jakarta.persistence.jdbc.user",
                "jakarta.persistence.jdbc.password", "hibernate.show_sql"}) System.clearProperty(clave);
    }

    @BeforeEach
    void prepararDatos() throws Exception {
        try (var conexion = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             var sentencia = conexion.createStatement()) {
            sentencia.execute("TRUNCATE inv_movimientos, inv_prestamos, inv_productos, inv_proveedores, inv_categorias, usuarios, roles RESTART IDENTITY CASCADE");
        }
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            Rol admin = new Rol("ADMIN");
            Rol estudiante = new Rol("ESTUDIANTE");
            em.persist(admin);
            em.persist(estudiante);
            Usuario usuario = new Usuario("Admin prueba", "admin@prueba.cl", "prueba", true, admin);
            em.persist(usuario);
            em.persist(new Usuario("Estudiante prueba", "estudiante@prueba.cl", "prueba", true, estudiante));
            Categoria categoria = new Categoria("Instrumental");
            em.persist(categoria);
            em.persist(new Categoria("Otra"));
            em.getTransaction().commit();
            categoriaId = categoria.getId();
            usuarioId = usuario.getId();
        } finally {
            em.close();
        }
    }

    @Test
    void registraProveedorYProductoYConsultaConFiltros() {
        Proveedor proveedor = servicioProveedores.registrar(new NuevoProveedorDTO(
                " prov-1 ", "Proveedor Sur", "+56 912345678", "ventas@sur.cl", "Calle 1"));
        Producto producto = inventario.registrarProducto(new NuevoProductoDTO(
                "EQUIPO", " eq-01 ", "Microscopio", "Óptico", categoriaId, proveedor.getId(), null));
        assertNotNull(producto.getId());
        assertEquals(1, proveedores.listar().size());
        assertEquals("ventas@sur.cl", proveedores.buscarPorId(proveedor.getId()).orElseThrow().getCorreo());
        var encontrados = inventario.consultar(categoriaId, " MICRO ");
        assertEquals(1, encontrados.size());
        // Acceso después del cierre del EntityManager: comprueba JOIN FETCH.
        assertEquals("Instrumental", encontrados.getFirst().getCategoria().getNombre());
        assertEquals("PROV-1", encontrados.getFirst().getProveedor().getIdentificador());
        assertTrue(inventario.consultar(categoriaId + 1, "micro").isEmpty());
        assertTrue(inventario.consultar(null, "inexistente").isEmpty());
    }

    @Test
    void unicidadDelProveedorEnServicioYBaseConRollback() {
        servicioProveedores.registrar(new NuevoProveedorDTO("PROV-1", "Primero", null, null, null));
        assertThrows(ReglaNegocioException.class, () -> servicioProveedores.registrar(
                new NuevoProveedorDTO(" prov-1 ", "Segundo", null, null, null)));
        // Omite la consulta previa para probar el índice ante una carrera de registros.
        assertThrows(ReglaNegocioException.class, () -> proveedores.guardar(
                new Proveedor(" prov-1 ", "Duplicado", null, null, null)));
        assertEquals(1, proveedores.listar().size());
        servicioProveedores.registrar(new NuevoProveedorDTO("PROV-2", "Posterior", null, null, null));
        assertEquals(2, proveedores.listar().size(), "La conexión sigue utilizable tras el rollback");
    }

    @Test
    void movimientosPersistenSaldoYReviertenAnteErrores() {
        Insumo insumo = (Insumo) inventario.registrarProducto(new NuevoProductoDTO(
                "INSUMO", "INS-01", "Guantes", null, categoriaId, null, 5));
        stock.registrarStockInicial(insumo.getId(), 10);
        assertThrows(ReglaNegocioException.class, () -> stock.registrarStockInicial(insumo.getId(), 20));
        stock.registrarEntrada(insumo.getId(), usuarioId, 3);
        stock.registrarSalida(insumo.getId(), usuarioId, 9);
        assertEquals(4, recargar(Insumo.class, insumo.getId()).getStockActual());
        assertEquals(1, inventario.insumosConStockBajo().size());
        var salidas = stock.historial(TipoMovimiento.SALIDA);
        assertEquals(1, salidas.size());
        assertEquals(9, salidas.getFirst().getCantidad());
        assertEquals("Admin prueba", salidas.getFirst().getUsuario().getNombre());
        assertThrows(ReglaNegocioException.class, () -> stock.registrarSalida(insumo.getId(), usuarioId, 5));
        // La FK falla después de cambiar el saldo en memoria: ambos cambios deben revertirse.
        assertThrows(RuntimeException.class, () -> stock.registrarEntrada(insumo.getId(), 99999L, 2));
        assertEquals(4, recargar(Insumo.class, insumo.getId()).getStockActual());
        assertEquals(2, stock.historial(null).size());
    }

    @Test
    void prestamoYDevolucionMantienenDisponibilidadYAuditoria() {
        Equipo equipo = (Equipo) inventario.registrarProducto(new NuevoProductoDTO(
                "EQUIPO", "EQ-01", "Balanza", null, categoriaId, null, null));
        Prestamo prestamo = servicioPrestamos.solicitarPrestamo(equipo.getId(), usuarioId);
        assertEquals(EstadoEquipo.PRESTADO, recargar(Equipo.class, equipo.getId()).getEstado());
        assertTrue(servicioPrestamos.equiposDisponibles().isEmpty());
        assertThrows(ReglaNegocioException.class, () -> servicioPrestamos.solicitarPrestamo(equipo.getId(), usuarioId));
        assertEquals(1, servicioPrestamos.prestamosActivos().size());
        servicioPrestamos.registrarDevolucion(prestamo.getId(), usuarioId);
        Prestamo devuelto = servicioPrestamos.prestamosDeUsuario(usuarioId).getFirst();
        assertEquals(EstadoPrestamo.FINALIZADO, devuelto.getEstado());
        assertEquals(usuarioId, devuelto.getDevueltoPor().getId());
        assertFalse(devuelto.getFechaDevolucion().isBefore(devuelto.getFechaPrestamo()));
        assertEquals(EstadoEquipo.DISPONIBLE, recargar(Equipo.class, equipo.getId()).getEstado());
        assertThrows(ReglaNegocioException.class, () -> servicioPrestamos.registrarDevolucion(prestamo.getId(), usuarioId));
        assertTrue(servicioPrestamos.prestamosActivos().isEmpty());
        assertEquals(1, servicioPrestamos.equiposDisponibles().size());
    }

    @Test
    void cu06HttpProtegeRolesConservaDatosYRegistra() throws Exception {
        Javalin app = Main.createApp().start(0);
        try {
            String base = "http://localhost:" + app.port();
            HttpClient anonimo = cliente();
            for (String ruta : new String[]{"/inventario/proveedores", "/inventario/proveedores/nuevo"}) {
                assertEquals("/login", enviar(anonimo, base + ruta, null).headers().firstValue("Location").orElseThrow());
            }
            HttpClient estudiante = cliente();
            assertEquals(302, enviar(estudiante, base + "/login", "correo=estudiante%40prueba.cl&password=prueba").statusCode());
            for (String ruta : new String[]{"/inventario/proveedores", "/inventario/proveedores/nuevo"}) {
                assertEquals("/inventario", enviar(estudiante, base + ruta, null).headers().firstValue("Location").orElseThrow());
            }
            assertEquals("/inventario", enviar(estudiante, base + "/inventario/proveedores/nuevo",
                    "identificador=PROHIBIDO&nombre=No").headers().firstValue("Location").orElseThrow());
            assertTrue(proveedores.listar().isEmpty());
            HttpClient admin = cliente();
            assertEquals(302, enviar(admin, base + "/login", "correo=admin%40prueba.cl&password=prueba").statusCode());
            assertEquals(200, enviar(admin, base + "/inventario/proveedores/nuevo", null).statusCode());
            var invalido = enviar(admin, base + "/inventario/proveedores/nuevo", "identificador=WEB-1&nombre=Conservar&correo=incorrecto");
            assertEquals(400, invalido.statusCode());
            assertTrue(invalido.body().contains("Conservar"));
            assertTrue(proveedores.listar().isEmpty());
            String datos = "identificador=WEB-1&nombre=Proveedor+Web&correo=web%40proveedor.cl";
            assertEquals(302, enviar(admin, base + "/inventario/proveedores/nuevo", datos).statusCode());
            var listado = enviar(admin, base + "/inventario/proveedores", null);
            assertEquals(200, listado.statusCode());
            assertTrue(listado.body().contains("Proveedor Web"));
            assertTrue(listado.body().contains("registrado correctamente"));
            assertEquals(400, enviar(admin, base + "/inventario/proveedores/nuevo", datos).statusCode());
            assertEquals(1, proveedores.listar().size());
            var formularioProducto = enviar(admin, base + "/inventario/productos/nuevo", null);
            assertEquals(200, formularioProducto.statusCode());
            assertTrue(formularioProducto.body().contains("Proveedor Web"));
        } finally {
            app.stop();
        }
    }

    private static HttpClient cliente() {
        return HttpClient.newBuilder().cookieHandler(new CookieManager()).followRedirects(HttpClient.Redirect.NEVER).build();
    }

    private static HttpResponse<String> enviar(HttpClient cliente, String url, String formulario) throws Exception {
        var peticion = HttpRequest.newBuilder(URI.create(url));
        if (formulario == null) peticion.GET();
        else peticion.header("Content-Type", "application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(formulario));
        return cliente.send(peticion.build(), HttpResponse.BodyHandlers.ofString());
    }

    private <T> T recargar(Class<T> tipo, Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        try { return em.find(tipo, id); }
        finally { em.close(); }
    }
}
