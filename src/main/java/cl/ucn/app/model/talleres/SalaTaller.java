package cl.ucn.app.model.talleres;

import jakarta.persistence.*;

/**
 * Sala o espacio donde se imparte un taller, con su capacidad permitida.
 * Si cupoMinimo y cupoMaximo son null (ej. SIN SALA ASIGNADA), el espacio no tiene límite de cupos.
 */
@Entity
@Table(name = "salas_taller")
public class SalaTaller {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String codigo;

    @Column(nullable = false, length = 60)
    private String pabellon;

    @Column(name = "cupo_minimo")
    private Integer cupoMinimo;

    @Column(name = "cupo_maximo")
    private Integer cupoMaximo;

    @Column(length = 200)
    private String descripcion;

    public SalaTaller() {
    }

    public SalaTaller(String codigo, String pabellon, Integer cupoMinimo, Integer cupoMaximo, String descripcion) {
        this.codigo = codigo;
        this.pabellon = pabellon;
        this.cupoMinimo = cupoMinimo;
        this.cupoMaximo = cupoMaximo;
        this.descripcion = descripcion;
    }

    /** Espacio abierto sin límite de estudiantes (ej. SIN SALA ASIGNADA). */
    public boolean esSinLimite() {
        return cupoMinimo == null && cupoMaximo == null;
    }

    /** Sala con capacidad fija (ej. Pabellón D1 = 15, Pabellón G4 = 20, Sala de Proyectos = 10). */
    public boolean esCupoFijo() {
        return cupoMinimo != null && cupoMinimo.equals(cupoMaximo);
    }

    /** Verifica si el cupo dado es válido para esta sala. */
    public boolean admiteCupo(Integer cupo) {
        if (esSinLimite()) {
            return cupo == null;
        }
        return cupo != null && cupo >= cupoMinimo && cupo <= cupoMaximo;
    }

    public String etiquetaCupo() {
        if (esSinLimite()) {
            return "Sin límite";
        }
        if (esCupoFijo()) {
            return cupoMaximo + " cupos";
        }
        return cupoMinimo + "–" + cupoMaximo + " cupos";
    }

    public String etiquetaCompleta() {
        return codigo + " (" + etiquetaCupo() + ")";
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getPabellon() { return pabellon; }
    public Integer getCupoMinimo() { return cupoMinimo; }
    public Integer getCupoMaximo() { return cupoMaximo; }
    public String getDescripcion() { return descripcion; }

    public void setId(Long id) { this.id = id; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public void setPabellon(String pabellon) { this.pabellon = pabellon; }
    public void setCupoMinimo(Integer cupoMinimo) { this.cupoMinimo = cupoMinimo; }
    public void setCupoMaximo(Integer cupoMaximo) { this.cupoMaximo = cupoMaximo; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
}
