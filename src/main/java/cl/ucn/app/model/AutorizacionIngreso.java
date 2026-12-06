
package cl.ucn.app.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "autorizaciones_ingreso")
public class AutorizacionIngreso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehiculo_id", nullable = false)
    private Vehiculo vehiculo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "estacionamiento_id", nullable = false)
    private Estacionamiento estacionamiento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "autorizado_por", nullable = false)
    private Usuario autorizadoPor;

    @Column(name = "fecha_hora_autorizacion", nullable = false)
    private LocalDateTime fechaHoraAutorizacion;

    @Column(name = "fecha_hora_vencimiento", nullable = false)
    private LocalDateTime fechaHoraVencimiento;

    @Column(nullable = false, length = 255)
    private String motivo;

    protected AutorizacionIngreso() {
    }

    public AutorizacionIngreso(
            Vehiculo vehiculo,
            Estacionamiento estacionamiento,
            Usuario autorizadoPor,
            LocalDateTime fechaHoraAutorizacion,
            LocalDateTime fechaHoraVencimiento,
            String motivo) {

        this.vehiculo = vehiculo;
        this.estacionamiento = estacionamiento;
        this.autorizadoPor = autorizadoPor;
        this.fechaHoraAutorizacion = fechaHoraAutorizacion;
        this.fechaHoraVencimiento = fechaHoraVencimiento;
        this.motivo = motivo;
    }

    public Long getId() { return id; }

    public Vehiculo getVehiculo() { return vehiculo; }

    public Estacionamiento getEstacionamiento() {
        return estacionamiento;
    }

    public Usuario getAutorizadoPor() {
        return autorizadoPor;
    }

    public LocalDateTime getFechaHoraAutorizacion() {
        return fechaHoraAutorizacion;
    }

    public LocalDateTime getFechaHoraVencimiento() {
        return fechaHoraVencimiento;
    }

    public String getMotivo() { return motivo; }

    public boolean estaVigente(LocalDateTime ahora) {
        return !ahora.isBefore(fechaHoraAutorizacion)
                && ahora.isBefore(fechaHoraVencimiento);
    }
}
