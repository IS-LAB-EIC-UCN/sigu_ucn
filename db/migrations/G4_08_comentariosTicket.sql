-- HU04: Comentarios de tickets de soporte

CREATE TABLE comentarios_soporte (
    id BIGSERIAL PRIMARY KEY,
    ticket_id BIGINT NOT NULL,
    usuario_id BIGINT NOT NULL,
    contenido TEXT NOT NULL,
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_comentarios_soporte_ticket
        FOREIGN KEY (ticket_id)
        REFERENCES tickets(id) ON DELETE CASCADE,

    CONSTRAINT fk_comentarios_soporte_usuario
        FOREIGN KEY (usuario_id)
        REFERENCES usuarios(id) ON DELETE RESTRICT,

    CONSTRAINT chk_comentarios_soporte_contenido
        CHECK (contenido ~ '[^[:space:]]' AND char_length(contenido) <= 2000)
);

CREATE INDEX idx_comentarios_soporte_ticket_fecha ON comentarios_soporte(ticket_id, fecha, id);