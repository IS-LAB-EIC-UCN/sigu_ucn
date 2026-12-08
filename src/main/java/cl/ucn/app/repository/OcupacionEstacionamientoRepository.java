
package cl.ucn.app.repository;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

import org.postgresql.util.PSQLException;

import cl.ucn.app.config.JPAUtil;
import cl.ucn.app.model.AutorizacionIngreso;
import cl.ucn.app.model.Estacionamiento;
import cl.ucn.app.model.OcupacionEstacionamiento;
import cl.ucn.app.model.ReservaEstacionamiento;
import cl.ucn.app.model.Usuario;
import cl.ucn.app.model.Vehiculo;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.LockModeType;

public class OcupacionEstacionamientoRepository {

    private final Supplier<EntityManager> entityManagerSupplier;

    public OcupacionEstacionamientoRepository() {
        this(JPAUtil::getEntityManager);
    }

    public OcupacionEstacionamientoRepository(
            Supplier<EntityManager> entityManagerSupplier) {

        this.entityManagerSupplier =
                Objects.requireNonNull(entityManagerSupplier);
    }

    public <T> T enTransaccion(Function<EntityManager, T> operacion) {
        try (EntityManager em = entityManagerSupplier.get()) {

            EntityTransaction tx = em.getTransaction();

            try {
                tx.begin();

                em.createNativeQuery(
                    "SET TRANSACTION ISOLATION LEVEL READ COMMITTED"
                ).executeUpdate();

                T resultado = operacion.apply(em);
                tx.commit();

                return resultado;

            } catch (RuntimeException error) {
                try {
                    if (tx.isActive()) {
                        tx.rollback();
                    }
                } catch (RuntimeException rollbackError) {
                    error.addSuppressed(rollbackError);
                }

                throw traducirConflicto(error);
            }
        }
    }

    public Usuario buscarUsuarioConRol(EntityManager em, Long id) {
        if (id == null) {
            return null;
        }

        return em.createQuery(
                "SELECT u FROM Usuario u JOIN FETCH u.rol "
                + "WHERE u.id = :id", Usuario.class)
                .setParameter("id", id)
                .getResultList()
                .stream().findFirst().orElse(null);
    }

    public Vehiculo buscarPorPatente(
            EntityManager em, String patente) {

        return em.createQuery(
                "SELECT v FROM Vehiculo v JOIN FETCH v.propietario "
                + "WHERE v.patente = :patente", Vehiculo.class)
                .setParameter("patente", patente)
                .getResultList()
                .stream().findFirst().orElse(null);
    }

    public Long buscarEspacioReservaVigente(
            EntityManager em, Long vehiculoId, LocalDateTime ahora) {

        return em.createQuery(
                "SELECT r.estacionamiento.id FROM ReservaEstacionamiento r "
                + "WHERE r.vehiculo.id = :vehiculo "
                + "AND r.estado = 'APROBADA' "
                + "AND r.fechaHoraInicio <= :ahora "
                + "AND r.fechaHoraFin > :ahora", Long.class)
                .setParameter("vehiculo", vehiculoId)
                .setParameter("ahora", ahora)
                .getResultList()
                .stream().findFirst().orElse(null);
    }

    public ReservaEstacionamiento buscarReservaVigente(
            EntityManager em, Long vehiculoId, LocalDateTime ahora) {

        return em.createQuery(
                "SELECT r FROM ReservaEstacionamiento r "
                + "WHERE r.vehiculo.id = :vehiculo "
                + "AND r.estado = 'APROBADA' "
                + "AND r.fechaHoraInicio <= :ahora "
                + "AND r.fechaHoraFin > :ahora",
                ReservaEstacionamiento.class)
                .setParameter("vehiculo", vehiculoId)
                .setParameter("ahora", ahora)
                .getResultList()
                .stream().findFirst().orElse(null);
    }

    public Long buscarEspacioAutorizacion(
            EntityManager em, Long id, Long vehiculoId) {

        return em.createQuery(
                "SELECT a.estacionamiento.id FROM AutorizacionIngreso a "
                + "WHERE a.id = :id AND a.vehiculo.id = :vehiculo",
                Long.class)
                .setParameter("id", id)
                .setParameter("vehiculo", vehiculoId)
                .getResultList()
                .stream().findFirst().orElse(null);
    }

    public AutorizacionIngreso buscarAutorizacion(
            EntityManager em, Long id) {

        return em.find(AutorizacionIngreso.class, id);
    }

    public Long buscarEspacioPorCodigo(
            EntityManager em, String codigo) {

        return em.createQuery(
                "SELECT e.id FROM Estacionamiento e "
                + "WHERE e.codigo = :codigo", Long.class)
                .setParameter("codigo", codigo)
                .getResultList()
                .stream().findFirst().orElse(null);
    }

    public Estacionamiento bloquearEspacio(
            EntityManager em, Long id) {

        return em.find(
                Estacionamiento.class, id,
                LockModeType.PESSIMISTIC_WRITE);
    }

    public void bloquearVehiculo(EntityManager em, Vehiculo vehiculo) {
        em.refresh(vehiculo, LockModeType.PESSIMISTIC_WRITE);
    }

    public boolean existeOcupacionActivaPorVehiculo(
            EntityManager em, Long id) {

        return !em.createQuery(
                "SELECT o.id FROM OcupacionEstacionamiento o "
                + "WHERE o.vehiculo.id = :id "
                + "AND o.fechaHoraSalida IS NULL", Long.class)
                .setParameter("id", id)
                .setMaxResults(1)
                .getResultList().isEmpty();
    }

    public boolean existeOcupacionActivaPorEspacio(
            EntityManager em, Long id) {

        return !em.createQuery(
                "SELECT o.id FROM OcupacionEstacionamiento o "
                + "WHERE o.estacionamiento.id = :id "
                + "AND o.fechaHoraSalida IS NULL", Long.class)
                .setParameter("id", id)
                .setMaxResults(1)
                .getResultList().isEmpty();
    }

    public boolean existeReservaEnConflicto(
            EntityManager em, Long vehiculoId,
            Long espacioId, LocalDateTime ahora) {

        return !em.createQuery(
                "SELECT r.id FROM ReservaEstacionamiento r "
                + "WHERE (r.vehiculo.id = :vehiculo "
                + "OR r.estacionamiento.id = :espacio) "
                + "AND r.estado IN ('PENDIENTE', 'APROBADA') "
                + "AND r.fechaHoraInicio <= :ahora "
                + "AND r.fechaHoraFin > :ahora", Long.class)
                .setParameter("vehiculo", vehiculoId)
                .setParameter("espacio", espacioId)
                .setParameter("ahora", ahora)
                .setMaxResults(1)
                .getResultList().isEmpty();
    }

    public boolean autorizacionUtilizada(
            EntityManager em, Long id) {

        return !em.createQuery(
                "SELECT o.id FROM OcupacionEstacionamiento o "
                + "WHERE o.autorizacion.id = :id", Long.class)
                .setParameter("id", id)
                .setMaxResults(1)
                .getResultList().isEmpty();
    }

    public void guardarAutorizacion(
            EntityManager em, AutorizacionIngreso autorizacion) {

        em.persist(autorizacion);
        em.flush();
    }

    public void guardarOcupacion(
            EntityManager em, OcupacionEstacionamiento ocupacion) {

        em.persist(ocupacion);
        em.flush();
    }

    private RuntimeException traducirConflicto(RuntimeException error) {

        for (Throwable causa = error;
                causa != null; causa = causa.getCause()) {

            if (causa instanceof PSQLException sql
                    && "23505".equals(sql.getSQLState())
                    && sql.getServerErrorMessage() != null) {

                String restriccion =
                        sql.getServerErrorMessage().getConstraint();

                if ("uq_ocupacion_espacio_activo".equals(restriccion)) {
                    return new IllegalArgumentException(
                            "El estacionamiento está ocupado.", error);
                }

                if ("uq_ocupacion_vehiculo_activo".equals(restriccion)) {
                    return new IllegalArgumentException(
                            "El vehículo ya tiene un ingreso activo.", error);
                }

                if ("ocupaciones_estacionamiento_autorizacion_id_key"
                        .equals(restriccion)) {
                    return new IllegalArgumentException(
                            "La autorización ya fue utilizada.", error);
                }
            }

            if (causa instanceof SQLException sql
                    && ("40P01".equals(sql.getSQLState())
                    || "40001".equals(sql.getSQLState()))) {

                return new IllegalArgumentException(
                        "Otra solicitud coincidió con el ingreso. Inténtalo nuevamente.",
                        error);
            }
        }

        return error;
    }

    public List<String> listarPatentes(EntityManager em) {

        return em.createQuery(
                        "SELECT v.patente FROM Vehiculo v "
                                + "WHERE v.propietario.activo = true "
                                + "ORDER BY v.patente",
                        String.class)
                .getResultList();
    }

    public List<String> listarCodigosDisponibles(
            EntityManager em, LocalDateTime ahora) {

        return em.createQuery(
                        "SELECT e.codigo FROM Estacionamiento e "
                                + "WHERE e.habilitado = true "
                                + "AND NOT EXISTS (SELECT o.id FROM OcupacionEstacionamiento o "
                                + "WHERE o.estacionamiento.id = e.id AND o.fechaHoraSalida IS NULL) "
                                + "AND NOT EXISTS (SELECT r.id FROM ReservaEstacionamiento r "
                                + "WHERE r.estacionamiento.id = e.id "
                                + "AND r.estado IN ('PENDIENTE', 'APROBADA') "
                                + "AND r.fechaHoraInicio <= :ahora AND r.fechaHoraFin > :ahora) "
                                + "ORDER BY e.codigo",
                        String.class)
                .setParameter("ahora", ahora)
                .getResultList();
    }

    // ===== HU-07: salida y tiempo de uso =====

    /**
     * HU-07-01: ocupación activa (sin salida) del vehículo, o null si no tiene ingreso.
     * Llamar después de bloquearVehiculo para evitar salidas duplicadas concurrentes.
     */
    public OcupacionEstacionamiento buscarOcupacionActivaPorVehiculo(
            EntityManager em, Long vehiculoId) {

        return em.createQuery(
                "SELECT o FROM OcupacionEstacionamiento o "
                + "WHERE o.vehiculo.id = :vehiculo "
                + "AND o.fechaHoraSalida IS NULL",
                OcupacionEstacionamiento.class)
                .setParameter("vehiculo", vehiculoId)
                .getResultList()
                .stream().findFirst().orElse(null);
    }

    /** HU-07-02/04: persiste la hora de salida; con eso el espacio queda libre. */
    public void guardarSalida(
            EntityManager em, OcupacionEstacionamiento ocupacion) {

        em.flush();
    }

    /**
     * HU-07-04: inicio de la primera reserva de otra persona en el mismo espacio
     * que se cruzó con la estadía (sobretiempo). Null si ninguna se vio afectada.
     */
    public LocalDateTime buscarInicioReservaAfectada(
            EntityManager em, Long espacioId, Long reservaPropiaId,
            LocalDateTime desde, LocalDateTime hasta) {

        return em.createQuery(
                "SELECT MIN(r.fechaHoraInicio) FROM ReservaEstacionamiento r "
                + "WHERE r.estacionamiento.id = :espacio "
                + "AND r.id <> :propia "
                + "AND r.estado IN ('PENDIENTE', 'APROBADA') "
                + "AND r.fechaHoraInicio < :hasta "
                + "AND r.fechaHoraFin > :desde", LocalDateTime.class)
                .setParameter("espacio", espacioId)
                .setParameter("propia", reservaPropiaId == null ? -1L : reservaPropiaId)
                .setParameter("desde", desde)
                .setParameter("hasta", hasta)
                .getSingleResult();
    }

    /** HU-07-06: vehículos que siguen dentro, para mostrarlos al encargado. */
    public List<OcupacionEstacionamiento> listarOcupacionesActivas(
            EntityManager em) {

        return em.createQuery(
                "SELECT o FROM OcupacionEstacionamiento o "
                + "JOIN FETCH o.vehiculo "
                + "JOIN FETCH o.estacionamiento "
                + "WHERE o.fechaHoraSalida IS NULL "
                + "ORDER BY o.fechaHoraIngreso",
                OcupacionEstacionamiento.class)
                .getResultList();
    }

    
public List<OcupacionEstacionamiento> buscarHistorial(
        EntityManager em,
        Long usuarioId,
        String patente,
        LocalDateTime fechaDesde,
        LocalDateTime fechaHasta) {

        StringBuilder jpql = new StringBuilder(
                "SELECT o FROM OcupacionEstacionamiento o "
                + "JOIN FETCH o.vehiculo v "
                + "JOIN FETCH v.propietario propietario "
                + "JOIN FETCH o.estacionamiento "
                + "JOIN FETCH o.registradoPor "
                + "WHERE 1=1 "
        );

        if (usuarioId != null) {
            jpql.append("AND propietario.id = :usuarioId ");
        }

        if (patente != null && !patente.isBlank()) {
            jpql.append("AND UPPER(v.patente) LIKE :patente ");
        }

        if (fechaDesde != null) {
            jpql.append("AND o.fechaHoraIngreso >= :fechaDesde ");
        }

        if (fechaHasta != null) {
            jpql.append("AND o.fechaHoraIngreso < :fechaHasta ");
        }

        jpql.append("ORDER BY o.fechaHoraIngreso DESC, o.id DESC");

        var query = em.createQuery(
                jpql.toString(),
                OcupacionEstacionamiento.class
        );

        if (usuarioId != null) {
            query.setParameter("usuarioId", usuarioId);
        }

        if (patente != null && !patente.isBlank()) {
            query.setParameter("patente", patente);
        }

        if (fechaDesde != null) {
            query.setParameter("fechaDesde", fechaDesde);
        }

        if (fechaHasta != null) {
            query.setParameter("fechaHasta", fechaHasta);
        }

        return query.getResultList();
    }



    public List<AutorizacionIngreso> listarAutorizacionesVigentes(
            EntityManager em, LocalDateTime ahora) {

        return em.createQuery(
                        "SELECT a FROM AutorizacionIngreso a "
                                + "JOIN FETCH a.vehiculo "
                                + "JOIN FETCH a.estacionamiento "
                                + "WHERE a.fechaHoraAutorizacion <= :ahora "
                                + "AND a.fechaHoraVencimiento > :ahora "
                                + "AND NOT EXISTS (SELECT o.id FROM OcupacionEstacionamiento o "
                                + "WHERE o.autorizacion.id = a.id) "
                                + "ORDER BY a.id",
                        AutorizacionIngreso.class)
                .setParameter("ahora", ahora)
                .getResultList();
    }

}

