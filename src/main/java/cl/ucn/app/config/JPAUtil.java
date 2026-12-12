package cl.ucn.app.config;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import java.util.HashMap;
import java.util.Map;

public final class JPAUtil {

    private static final String PERSISTENCE_UNIT_NAME = "siguPU";
    private static EntityManagerFactory entityManagerFactory;

    private JPAUtil() {
    }

    public static synchronized EntityManagerFactory getEntityManagerFactory() {
        if (entityManagerFactory == null) {
            // Permite usar una base aislada sin modificar persistence.xml.
            Map<String, Object> propiedades = new HashMap<>();
            for (String clave : new String[]{"jakarta.persistence.jdbc.url", "jakarta.persistence.jdbc.user",
                    "jakarta.persistence.jdbc.password", "hibernate.show_sql"}) {
                String valor = System.getProperty(clave);
                if (valor != null) propiedades.put(clave, valor);
            }
            entityManagerFactory = Persistence.createEntityManagerFactory(PERSISTENCE_UNIT_NAME, propiedades);
        }
        return entityManagerFactory;
    }

    public static EntityManager getEntityManager() {
        return getEntityManagerFactory().createEntityManager();
    }

    public static synchronized void shutdown() {
        if (entityManagerFactory != null && entityManagerFactory.isOpen()) {
            entityManagerFactory.close();
        }
        entityManagerFactory = null;
    }
}
