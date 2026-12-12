package cl.ucn.app.model;

import cl.ucn.app.util.FechasInventario;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Registro de una entrada o salida de un insumo
 * Regla de negocio: toda salida debe quedar registrada.
 * Auditabilidad: guarda fecha (UTC), usuario, reponsable, tipo.
 */

@Entity
@Table(name = "inv_movimientos")
public class MovimientoInventario {

    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "insumo_id", nullable = false)
    private Insumo insumo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoMovimiento tipo;

    @Column(nullable = false)
    private Integer cantidad;

    @Column(nullable = false)
    private LocalDateTime fecha;

    public MovimientoInventario() {

    }

    public MovimientoInventario(Insumo insumo, Usuario usuario, 
        TipoMovimiento tipo, int cantidad){
            this.insumo = insumo;
            this.usuario = usuario;
            this.tipo = tipo;
            this.cantidad = cantidad;
            this.fecha = FechasInventario.ahoraUtc();
    }

    public Long getId() { return id; }
    public Insumo getInsumo() { return insumo; }
    public Usuario getUsuario() { return usuario; }
    public TipoMovimiento getTipo() { return tipo; }
    public Integer getCantidad() { return cantidad; }
    public LocalDateTime getFecha() { return fecha; }
}
