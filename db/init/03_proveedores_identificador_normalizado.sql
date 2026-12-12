-- Mismo índice de V001 para instalaciones nuevas.
CREATE UNIQUE INDEX IF NOT EXISTS uq_inv_proveedores_identificador_normalizado
    ON inv_proveedores (UPPER(TRIM(identificador)));
