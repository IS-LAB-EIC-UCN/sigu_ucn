package cl.ucn.app.dto.talleres;

/** Datos de entrada para que el administrador registre un participante (RF1). */
public record NuevoParticipante(String nombre, String correo, String password) {
}
