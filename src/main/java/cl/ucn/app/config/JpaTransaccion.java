package cl.ucn.app.config;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;

import java.sql.SQLException;
import java.util.function.Function;

public class JpaTransaccion implements Transaccion {

    private static final String SQLSTATE_UNICIDAD = "23505";

    public static boolean esViolacionDeUnicidad(Throwable error) {
        for (Throwable actual = error; actual != null; actual = actual.getCause()) {
            if (actual instanceof SQLException sql && SQLSTATE_UNICIDAD.equals(sql.getSQLState())) {
                return true;
            }
            if (actual.getCause() == actual) {
                break;
            }
        }
        return false;
    }

    @Override
    public <T> T ejecutar(Function<EntityManager, T> accion) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            EntityTransaction tx = em.getTransaction();
            tx.begin();
            try {
                T resultado = accion.apply(em);
                tx.commit();
                return resultado;
            } catch (RuntimeException | Error e) {
                // También ante un Error: si no, la transacción quedaría abierta con sus bloqueos.
                if (tx.isActive()) {
                    try {
                        tx.rollback();
                    } catch (RuntimeException rollbackError) {
                        e.addSuppressed(rollbackError);
                    }
                }
                throw e;
            }
        } finally {
            em.close();
        }
    }

    public static <T> T leer(Function<EntityManager, T> consulta) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return consulta.apply(em);
        } finally {
            em.close();
        }
    }
}
