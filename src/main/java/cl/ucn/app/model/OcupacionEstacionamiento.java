
package cl.ucn.app.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "ocupaciones_estacionamiento")
public class OcupacionEstacionamiento {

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
    @JoinColumn(name = "registrado_por", nullable = false)
    private Usuario registradoPor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reserva_id")
    private ReservaEstacionamiento reserva;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "autorizacion_id", unique = true)
    private AutorizacionIngreso autorizacion;

    @Column(name = "fecha_hora_ingreso", nullable = false)
    private LocalDateTime fechaHoraIngreso;

    @Column(name = "fecha_hora_salida")
    private LocalDateTime fechaHoraSalida;

    protected OcupacionEstacionamiento() {
    }

    public OcupacionEstacionamiento(
            Vehiculo vehiculo,
            Estacionamiento estacionamiento,
            Usuario registradoPor,
            ReservaEstacionamiento reserva,
            AutorizacionIngreso autorizacion,
            LocalDateTime fechaHoraIngreso) {

        this.vehiculo = vehiculo;
        this.estacionamiento = estacionamiento;
        this.registradoPor = registradoPor;
        this.reserva = reserva;
        this.autorizacion = autorizacion;
        this.fechaHoraIngreso = fechaHoraIngreso;
    }

    public Long getId() { return id; }

    public Vehiculo getVehiculo() { return vehiculo; }

    public Estacionamiento getEstacionamiento() {
        return estacionamiento;
    }

    public Usuario getRegistradoPor() {
        return registradoPor;
    }

    public ReservaEstacionamiento getReserva() {
        return reserva;
    }

    public AutorizacionIngreso getAutorizacion() {
        return autorizacion;
    }

    public LocalDateTime getFechaHoraIngreso() {
        return fechaHoraIngreso;
    }

    public LocalDateTime getFechaHoraSalida() {
        return fechaHoraSalida;
    }

    public boolean estaActiva() {
        return fechaHoraSalida == null;
    }

    public void registrarSalida(LocalDateTime salida) {
        if (!estaActiva() || salida == null
                || salida.isBefore(fechaHoraIngreso)) {

            throw new IllegalArgumentException(
                    "La salida no es válida.");
        }

        this.fechaHoraSalida = salida;
    }
}
