package cl.ucn.app.repository;

import cl.ucn.app.model.Proveedor;
import cl.ucn.app.exception.ReglaNegocioException;
import org.hibernate.exception.ConstraintViolationException;

import java.util.Locale;
import java.util.List;
import java.util.Optional;

public class JpaProveedorRepository extends JpaRepositorioBase implements ProveedorRepository {

    @Override
    public boolean existeIdentificador(String identificador) {
        return leer(em -> em.createQuery(
                        "SELECT COUNT(p) FROM Proveedor p WHERE UPPER(TRIM(p.identificador)) = :identificador", Long.class)
                .setParameter("identificador", identificador.trim().toUpperCase(Locale.ROOT))
                .getSingleResult() > 0);
    }

    @Override
    public void guardar(Proveedor proveedor) {
        try {
            enTransaccion(em -> {
                em.persist(proveedor);
                return null;
            });
        } catch (RuntimeException e) {
            // La consulta previa no evita una carrera entre dos registros simultáneos.
            for (Throwable causa = e; causa != null; causa = causa.getCause()) {
                if (causa instanceof ConstraintViolationException violacion
                        && "23505".equals(violacion.getSQLState())) {
                    throw new ReglaNegocioException("Ya existe un proveedor con ese identificador.");
                }
            }
            throw e;
        }
    }

    @Override
    public List<Proveedor> listar() {
        return leer(em -> em.createQuery("SELECT p FROM Proveedor p ORDER BY p.nombre", Proveedor.class)
                .getResultList());
    }

    @Override
    public Optional<Proveedor> buscarPorId(Long id) {
        return leer(em -> Optional.ofNullable(em.find(Proveedor.class, id)));
    }
}
