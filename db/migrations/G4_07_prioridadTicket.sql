-- HU08: Definir y modificar la prioridad de los tickets

ALTER TABLE tickets ADD COLUMN prioridad VARCHAR(10);
ALTER TABLE tickets
    ADD CONSTRAINT chk_tickets_prioridad check (prioridad IN ('BAJA', 'MEDIA', 'ALTA', 'URGENTE'));