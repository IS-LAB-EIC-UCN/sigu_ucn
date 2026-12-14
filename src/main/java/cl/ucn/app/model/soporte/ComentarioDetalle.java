package cl.ucn.app.model.soporte;

public record ComentarioDetalle (Long id, String autor, String contenido, String fecha) {
    public static ComentarioDetalle desde(Comentario comentario) {
        return new ComentarioDetalle(
                comentario.getId(), comentario.getAutor().getNombre(),
                comentario.getContenido(), comentario.getFecha().toString()
        );
    }
}
