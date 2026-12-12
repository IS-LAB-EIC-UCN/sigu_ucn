-- CU06: evita duplicados por mayúsculas o espacios, incluso en registros concurrentes.
-- Ejecutar una vez sobre bases existentes. Si hay duplicados previos, resolverlos
-- conservando sus referencias antes de aplicar el índice (no se borran datos aquí).
CREATE UNIQUE INDEX IF NOT EXISTS uq_inv_proveedores_identificador_normalizado
    ON inv_proveedores (UPPER(TRIM(identificador)));
