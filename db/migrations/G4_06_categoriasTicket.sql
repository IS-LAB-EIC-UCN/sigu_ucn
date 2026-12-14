CREATE TABLE categorias_soporte(
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL UNIQUE,
    descripcion TEXT,
    CONSTRAINT chk_categorias_soporte_nombre CHECK (LENGTH(TRIM(nombre)) > 0)
);

ALTER TABLE tickets ADD COLUMN categoria_id BIGINT;

ALTER TABLE tickets
    ADD CONSTRAINT fk_tickets_categoria_soporte
    FOREIGN KEY (categoria_id)  REFERENCES categorias_soporte(id)
    ON DELETE RESTRICT;

CREATE INDEX idx_tickets_categoria_id ON tickets(categoria_id);

INSERT INTO categorias_soporte (nombre, descripcion) VALUES
    ('Conectividad', 'Problemas de red, Wi-Fi o acceso a Internet.'),
    ('Hardware', 'Incidencias relacionadas con equipos físicos.'),
    ('Software', 'Problemas de aplicaciones y sistemas.'),
    ('Cuentas institucionales', 'Acceso a cuentas y servicios institucionales.'),
    ('Otros', 'Incidencias no cubiertas por las demás categorías.');