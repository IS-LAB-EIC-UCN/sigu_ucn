package cl.ucn.app.model.soporte;
import jakarta.persistence.*;

@Entity
@Table(name = "categorias_soporte")
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String nombre;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    protected Categoria() {}

    public Categoria(String nombre, String descripcion) {
        if (nombre == null || nombre.isBlank() || nombre.trim().length() > 100) {
            throw new IllegalArgumentException("El nombre de la categoría no es válido");
        }

        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    public Long getId() {return id;}
    public String getNombre() {return nombre;}
    public String getDescripcion() {return descripcion;}
}