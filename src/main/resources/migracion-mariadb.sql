-- =====================================================================
-- Migración SOLO PARA DESARROLLO con XAMPP (MariaDB).
-- Agrega columnas nuevas a tablas que ya existían en tu base local, porque
-- "CREATE TABLE IF NOT EXISTS" no modifica una tabla ya creada.
-- ADD COLUMN IF NOT EXISTS es sintaxis de MariaDB: por eso este archivo NO se usa en
-- producción (MySQL de Clever Cloud). Allí la base nace de cero con schema.sql, que ya
-- incluye estas columnas.
-- =====================================================================

-- Premio opcional del torneo
ALTER TABLE torneos ADD COLUMN IF NOT EXISTS premio VARCHAR(150) NULL;
