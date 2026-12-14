-- =====================================================================
-- Grupo 3 - Sistema de inscripción a talleres
-- Migración V003: salas con capacidad, asignación de docentes y propuestas
-- Aplicar después de G3_V001 y G3_V002.
-- =====================================================================

SET client_encoding = 'UTF8';

CREATE TABLE salas_taller (
    id           BIGSERIAL PRIMARY KEY,
    codigo       VARCHAR(50)  NOT NULL UNIQUE,
    pabellon     VARCHAR(60)  NOT NULL,
    cupo_minimo  INTEGER,
    cupo_maximo  INTEGER,
    descripcion  VARCHAR(200),
    CONSTRAINT chk_salas_taller_cupo CHECK (
        (cupo_minimo IS NULL AND cupo_maximo IS NULL)
        OR (cupo_minimo > 0 AND cupo_maximo >= cupo_minimo)
    )
);

-- Catálogo de salas y sus capacidades
INSERT INTO salas_taller (codigo, pabellon, cupo_minimo, cupo_maximo, descripcion) VALUES
    -- Pabellón D1 (15 cupos)
    ('D1-024', 'Pabellón D1', 15, 15, NULL),
    ('D1-025', 'Pabellón D1', 15, 15, NULL),
    ('D1-026', 'Pabellón D1', 15, 15, NULL),
    ('D1-027', 'Pabellón D1', 15, 15, NULL),
    ('D1-028', 'Pabellón D1', 15, 15, NULL),

    -- Pabellón G (15 cupos)
    ('G-010', 'Pabellón G', 15, 15, NULL),
    ('G-011', 'Pabellón G', 15, 15, NULL),
    ('G-012', 'Pabellón G', 15, 15, NULL),
    ('G-013', 'Pabellón G', 15, 15, NULL),

    -- Pabellón G1 (15 cupos)
    ('G1-006', 'Pabellón G1', 15, 15, NULL),
    ('G1-007', 'Pabellón G1', 15, 15, NULL),
    ('G1-008', 'Pabellón G1', 15, 15, NULL),
    ('G1-009', 'Pabellón G1', 15, 15, NULL),

    -- Pabellón G4 (20 cupos)
    ('G4-015', 'Pabellón G4', 20, 20, NULL),
    ('G4-016', 'Pabellón G4', 20, 20, NULL),
    ('G4-017', 'Pabellón G4', 20, 20, NULL),
    ('G4-018', 'Pabellón G4', 20, 20, NULL),
    ('G4-019', 'Pabellón G4', 20, 20, NULL),
    ('G4-020', 'Pabellón G4', 20, 20, NULL),
    ('G4-021', 'Pabellón G4', 20, 20, NULL),
    ('G4-022', 'Pabellón G4', 20, 20, NULL),
    ('G4-023', 'Pabellón G4', 20, 20, NULL),

    -- Pabellón G5 (20 cupos)
    ('G5-036', 'Pabellón G5', 20, 20, NULL),
    ('G5-037', 'Pabellón G5', 20, 20, NULL),
    ('G5-038', 'Pabellón G5', 20, 20, NULL),

    -- Pabellón G6 (20 cupos)
    ('G6-045', 'Pabellón G6', 20, 20, NULL),
    ('G6-046', 'Pabellón G6', 20, 20, NULL),
    ('G6-047', 'Pabellón G6', 20, 20, NULL),
    ('G6-048', 'Pabellón G6', 20, 20, NULL),
    ('G6-049', 'Pabellón G6', 20, 20, NULL),
    ('G6-050', 'Pabellón G6', 20, 20, NULL),
    ('G6-051', 'Pabellón G6', 20, 20, NULL),
    ('G6-053', 'Pabellón G6', 20, 20, NULL),
    ('G6-056', 'Pabellón G6', 20, 20, NULL),

    -- Pabellón X (10–20 cupos)
    ('X-104',       'Pabellón X', 10, 20, NULL),
    ('X-105',       'Pabellón X', 10, 20, NULL),
    ('X-106',       'Pabellón X', 10, 20, NULL),
    ('X-107',       'Pabellón X', 10, 20, NULL),
    ('X-204',       'Pabellón X', 10, 20, NULL),
    ('X-205',       'Pabellón X', 10, 20, NULL),
    ('X-206',       'Pabellón X', 10, 20, NULL),
    ('X-207',       'Pabellón X', 10, 20, NULL),
    ('X-208',       'Pabellón X', 10, 20, NULL),
    ('X-209',       'Pabellón X', 10, 20, NULL),
    ('X-212',       'Pabellón X', 10, 20, NULL),
    ('X-AUDITORIO', 'Pabellón X', 10, 20, NULL),

    -- Otras salas
    ('SALA DE PROYECTOS', 'Otras salas', 10, 10, NULL),
    ('SIN SALA ASIGNADA', 'Otras salas', NULL, NULL, 'Aire libre, zona de fútbol, zona de volleyball, biblioteca, etc.');

-- Extender talleres: docente asignado, sala, cupo ilimitado (NULL) y estado PENDIENTE (propuestas)
ALTER TABLE talleres ADD COLUMN docente_id BIGINT;
ALTER TABLE talleres ADD COLUMN sala_id BIGINT;

ALTER TABLE talleres
    ADD CONSTRAINT fk_talleres_docente
        FOREIGN KEY (docente_id) REFERENCES usuarios(id)
            ON UPDATE CASCADE ON DELETE RESTRICT;

ALTER TABLE talleres
    ADD CONSTRAINT fk_talleres_sala
        FOREIGN KEY (sala_id) REFERENCES salas_taller(id)
            ON UPDATE CASCADE ON DELETE RESTRICT;

ALTER TABLE talleres ALTER COLUMN cupo_maximo DROP NOT NULL;
ALTER TABLE talleres DROP CONSTRAINT chk_talleres_cupo;
ALTER TABLE talleres ADD CONSTRAINT chk_talleres_cupo
    CHECK (cupo_maximo IS NULL OR cupo_maximo > 0);

ALTER TABLE talleres ALTER COLUMN fecha DROP NOT NULL;
ALTER TABLE talleres ALTER COLUMN hora_inicio DROP NOT NULL;
ALTER TABLE talleres ALTER COLUMN hora_fin DROP NOT NULL;
ALTER TABLE talleres DROP CONSTRAINT chk_talleres_horas;
ALTER TABLE talleres ADD CONSTRAINT chk_talleres_horas
    CHECK ((hora_inicio IS NULL AND hora_fin IS NULL) OR (hora_inicio < hora_fin));

ALTER TABLE talleres DROP CONSTRAINT chk_talleres_estado;
ALTER TABLE talleres ADD CONSTRAINT chk_talleres_estado
    CHECK (estado IN ('ACTIVO', 'CANCELADO', 'PENDIENTE'));

CREATE INDEX idx_talleres_docente ON talleres(docente_id);
CREATE INDEX idx_talleres_sala    ON talleres(sala_id);

-- Asignar docente demo y salas a los talleres de prueba (sin alterar el cupo 2 de Oratoria para mantener la demo de lista de espera)
UPDATE talleres
SET docente_id = (SELECT id FROM usuarios WHERE correo = 'docente@sigu.cl'),
    sala_id    = (SELECT id FROM salas_taller WHERE codigo = 'G4-015'),
    lugar      = 'G4-015'
WHERE nombre = 'Introducción a Git y GitHub';

UPDATE talleres
SET docente_id = (SELECT id FROM usuarios WHERE correo = 'docente@sigu.cl')
WHERE nombre = 'Oratoria y presentaciones';

UPDATE talleres
SET sala_id = (SELECT id FROM salas_taller WHERE codigo = 'D1-024'),
    lugar   = 'D1-024'
WHERE nombre = 'Fotografía básica';

UPDATE talleres
SET sala_id     = (SELECT id FROM salas_taller WHERE codigo = 'SIN SALA ASIGNADA'),
    lugar       = 'SIN SALA ASIGNADA',
    cupo_maximo = NULL
WHERE nombre = 'Yoga para estudiantes';
