-- =====================================================================
-- ClutchZone - Datos iniciales (SDD-10). Todos los datos son ficticios.
-- Idempotente: INSERT IGNORE no duplica ni pisa registros ya existentes
-- (se apoya en los UNIQUE de nombre_rol, nombre_usuario y nombre).
-- =====================================================================

-- Los cinco roles
INSERT IGNORE INTO roles (nombre_rol, descripcion) VALUES
 ('ADMINISTRADOR', 'Controla usuarios, videojuegos, torneos y estadísticas globales'),
 ('ORGANIZADOR',   'Crea torneos, aprueba inscripciones y registra resultados'),
 ('JUGADOR',       'Se inscribe en torneos y consulta sus estadísticas'),
 ('COACH',         'Administra equipos e inscribe equipos en torneos'),
 ('VISITANTE',     'Consulta información pública sin cuenta');

-- Administrador de arranque. Clave temporal: Admin2026*  (BCrypt)
-- debe_cambiar_clave = TRUE: el sistema le exigirá cambiarla (SDD-24, Sprint 3).
INSERT IGNORE INTO usuarios
 (nombre_usuario, nombre_completo, correo, password_hash, activo, debe_cambiar_clave)
VALUES
 ('admin', 'Administrador ClutchZone', 'admin@clutchzone.local',
  '$2b$12$HzjFqpc5Elifa7ErLAUGjOsJjHlUaF7HzEakM2Ep1yjNopxQriPvu', TRUE, TRUE);

INSERT IGNORE INTO usuario_rol (id_usuario, id_rol)
SELECT u.id_usuario, r.id_rol
FROM usuarios u, roles r
WHERE u.nombre_usuario = 'admin' AND r.nombre_rol = 'ADMINISTRADOR';

-- Videojuegos de ejemplo
INSERT IGNORE INTO videojuegos (nombre, genero, plataforma, jugadores_por_equipo, activo) VALUES
 ('Valorant',          'Shooter táctico', 'PC',             5, TRUE),
 ('League of Legends', 'MOBA',            'PC',             5, TRUE),
 ('Counter-Strike 2',  'Shooter táctico', 'PC',             5, TRUE),
 ('Rocket League',     'Deportes',        'PC / Consola',   3, TRUE),
 ('EA Sports FC',      'Deportes',        'PC / Consola',   1, TRUE);
