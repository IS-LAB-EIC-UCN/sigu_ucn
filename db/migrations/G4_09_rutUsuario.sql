-- HU06: Identificador único para registro de usuarios.
ALTER TABLE usuarios ADD COLUMN IF NOT EXISTS rut VARCHAR(20);
CREATE UNIQUE INDEX IF NOT EXISTS idx_usuarios_rut ON usuarios(rut) WHERE rut IS NOT NULL;
INSERT INTO roles (nombre) VALUES ('FUNCIONARIO') ON CONFLICT (nombre) DO NOTHING;
