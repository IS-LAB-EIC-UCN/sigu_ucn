package cl.ucn.app.model.soporte;

import cl.ucn.app.model.Usuario;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "comentarios_soporte")
public class Comentario {
    public static final int MAX_CONTENIDO = 2000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private Ticket ticket;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario autor;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String contenido;

    @Column(nullable = false)
    private LocalDateTime fecha;

    protected Comentario() {}

    Comentario(Ticket ticket, Usuario autor, String contenido) {
        this.ticket = Objects.requireNonNull(ticket);
        this.autor = Objects.requireNonNull(autor);
        this.contenido = validarContenido(contenido);
        this.fecha = LocalDateTime.now();
    }

    public static String validarContenido(String contenido) {
        if (contenido == null || contenido.isBlank()) {
            throw new IllegalArgumentException("El comentario no puede estar vacío.");
        }

        String limpio = contenido.strip();

        if (limpio.length() > MAX_CONTENIDO) {
            throw new IllegalArgumentException("El comentario no puede superar los 2000 caracteres.");
        }
        return limpio;
    }

    public Long getId() {return id;}
    public Ticket getTicket() {return ticket;}
    public Usuario getAutor() {return autor;}
    public String getContenido() {return contenido;}
    public LocalDateTime getFecha() {return fecha;}
}