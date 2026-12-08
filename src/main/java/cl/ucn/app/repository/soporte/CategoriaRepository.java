package cl.ucn.app.repository.soporte;

import cl.ucn.app.model.soporte.Categoria;
import java.util.List;

public interface CategoriaRepository {
    List<Categoria> listar();
}
