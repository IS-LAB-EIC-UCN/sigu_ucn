package cl.ucn.app.service.soporte;

import cl.ucn.app.model.Usuario;
import cl.ucn.app.model.soporte.Ticket;
import cl.ucn.app.repository.soporte.BuscadorUsuarios;
import cl.ucn.app.repository.soporte.CreacionTicketRepository;

import java.util.Objects;

/** HU01: un solicitante (o un administrador, RN09) registra un ticket nuevo. */
public class CreacionTicketService {
    private final CreacionTicketRepository tickets;
    private final BuscadorUsuarios usuarios;
    private final AutorizacionSoporte autorizacion;

    public CreacionTicketService(CreacionTicketRepository tickets, BuscadorUsuarios usuarios,
                                 AutorizacionSoporte autorizacion) {
        this.tickets = Objects.requireNonNull(tickets);
        this.usuarios = Objects.requireNonNull(usuarios);
        this.autorizacion = Objects.requireNonNull(autorizacion);
    }

    public Ticket crearTicket(String titulo, String descripcion, Long usuarioId) {
        validarDatos(titulo, descripcion);

        if (usuarioId == null || usuarioId <= 0) {
            throw new IllegalArgumentException("Usuario no válido");
        }

        Usuario usuario = usuarios.buscarPorId(usuarioId);

        if (usuario == null || !Boolean.TRUE.equals(usuario.getActivo())) {
            throw new IllegalArgumentException("El usuario no existe o se encuentra inactivo.");
        }

        if (autorizacion.esTecnico(usuarioId)) {
            throw new SecurityException("Los técnicos no pueden crear tickets.");
        }

        return tickets.guardar(new Ticket(titulo.trim(), descripcion.trim(), usuario));
    }

    private void validarDatos(String titulo, String descripcion) {
        if (titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException("El título del ticket es obligatorio.");
        }
        if (titulo.trim().length() > 150) {
            throw new IllegalArgumentException("El título no puede superar los 150 caracteres.");
        }
        if (descripcion == null || descripcion.isBlank()) {
            throw new IllegalArgumentException("La descripción del ticket es obligatoria.");
        }
    }
}
