-- Ejecucción de migraciones grupo 4

\set ON_ERROR_STOP on

BEGIN;

\i /migrations/G4_01_createTickets.sql
\i /migrations/G4_02_asignarTecnico.sql
\i /migrations/G4_03_rolTecnico.sql
\i /migrations/G4_04_historialTickets.sql
\i /migrations/G4_05_cierreTicket.sql
\i /migrations/G4_06_categoriasTicket.sql
\i /migrations/G4_07_prioridadTicket.sql
\i /migrations/G4_08_comentariosTicket.sql
\i /migrations/G4_09_rutUsuario.sql

COMMIT;