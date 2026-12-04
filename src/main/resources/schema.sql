-- =====================================================================
-- ClutchZone - Esquema de base de datos (MariaDB de XAMPP / MySQL 8)
-- 9 entidades JPA + tabla intermedia usuario_rol.
-- Idempotente: se ejecuta en cada arranque (CREATE TABLE IF NOT EXISTS).
-- Los CHECK requieren MariaDB >= 10.2.1 o MySQL >= 8.0.16.
-- =====================================================================

-- 1. ROLES ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS roles (
    id_rol       BIGINT       NOT NULL AUTO_INCREMENT,
    nombre_rol   VARCHAR(30)  NOT NULL,
    descripcion  VARCHAR(255) NULL,
    PRIMARY KEY (id_rol),
    CONSTRAINT uq_roles_nombre UNIQUE (nombre_rol),
    CONSTRAINT ck_roles_nombre CHECK (nombre_rol IN
        ('ADMINISTRADOR','ORGANIZADOR','JUGADOR','COACH','VISITANTE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. USUARIOS ---------------------------------------------------------
-- password_hash: BCrypt (60 caracteres). token_*: recuperación de clave (30 min).
-- debe_cambiar_clave: exigido por SDD-24 (administrador inicial); ver nota de cambio.
CREATE TABLE IF NOT EXISTS usuarios (
    id_usuario          BIGINT       NOT NULL AUTO_INCREMENT,
    nombre_usuario      VARCHAR(50)  NOT NULL,
    nombre_completo     VARCHAR(120) NOT NULL,
    correo              VARCHAR(120) NOT NULL,
    password_hash       VARCHAR(100) NOT NULL,
    activo              BOOLEAN      NOT NULL DEFAULT TRUE,
    debe_cambiar_clave  BOOLEAN      NOT NULL DEFAULT FALSE,
    token_recuperacion  VARCHAR(100) NULL,
    token_expiracion    DATETIME     NULL,
    PRIMARY KEY (id_usuario),
    CONSTRAINT uq_usuarios_nombre_usuario UNIQUE (nombre_usuario),
    CONSTRAINT uq_usuarios_correo         UNIQUE (correo),
    CONSTRAINT uq_usuarios_token          UNIQUE (token_recuperacion)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. USUARIO_ROL (N:M) ------------------------------------------------
CREATE TABLE IF NOT EXISTS usuario_rol (
    id_usuario BIGINT NOT NULL,
    id_rol     BIGINT NOT NULL,
    PRIMARY KEY (id_usuario, id_rol),
    CONSTRAINT fk_usuario_rol_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuarios (id_usuario) ON DELETE CASCADE,
    CONSTRAINT fk_usuario_rol_rol FOREIGN KEY (id_rol)
        REFERENCES roles (id_rol) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. VIDEOJUEGOS ------------------------------------------------------
CREATE TABLE IF NOT EXISTS videojuegos (
    id_videojuego        BIGINT       NOT NULL AUTO_INCREMENT,
    nombre               VARCHAR(80)  NOT NULL,
    genero               VARCHAR(50)  NOT NULL,
    plataforma           VARCHAR(50)  NOT NULL,
    jugadores_por_equipo INT          NOT NULL,
    activo               BOOLEAN      NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id_videojuego),
    CONSTRAINT uq_videojuegos_nombre UNIQUE (nombre),
    CONSTRAINT ck_videojuegos_jpe CHECK (jugadores_por_equipo >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. TORNEOS ----------------------------------------------------------
CREATE TABLE IF NOT EXISTS torneos (
    id_torneo       BIGINT       NOT NULL AUTO_INCREMENT,
    nombre          VARCHAR(100) NOT NULL,
    modalidad       VARCHAR(15)  NOT NULL,
    formato         VARCHAR(40)  NOT NULL DEFAULT 'ELIMINACION_DIRECTA',
    cupos_maximos   INT          NOT NULL,
    fecha_inicio    DATETIME     NOT NULL,
    fecha_fin       DATETIME     NOT NULL,
    estado          VARCHAR(15)  NOT NULL DEFAULT 'BORRADOR',
    premio          VARCHAR(150) NULL,
    id_videojuego   BIGINT       NOT NULL,
    id_organizador  BIGINT       NOT NULL,
    PRIMARY KEY (id_torneo),
    CONSTRAINT ck_torneos_modalidad CHECK (modalidad IN ('INDIVIDUAL','POR_EQUIPOS')),
    CONSTRAINT ck_torneos_estado CHECK (estado IN
        ('BORRADOR','INSCRIPCIONES','EN_CURSO','FINALIZADO')),
    CONSTRAINT ck_torneos_cupos CHECK (cupos_maximos >= 2),
    CONSTRAINT ck_torneos_fechas CHECK (fecha_fin > fecha_inicio),
    CONSTRAINT fk_torneos_videojuego FOREIGN KEY (id_videojuego)
        REFERENCES videojuegos (id_videojuego),
    CONSTRAINT fk_torneos_organizador FOREIGN KEY (id_organizador)
        REFERENCES usuarios (id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. EQUIPOS ----------------------------------------------------------
CREATE TABLE IF NOT EXISTS equipos (
    id_equipo       BIGINT       NOT NULL AUTO_INCREMENT,
    nombre          VARCHAR(80)  NOT NULL,
    fecha_creacion  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    activo          BOOLEAN      NOT NULL DEFAULT TRUE,
    id_coach        BIGINT       NOT NULL,
    id_videojuego   BIGINT       NOT NULL,
    PRIMARY KEY (id_equipo),
    CONSTRAINT uq_equipos_nombre_juego UNIQUE (nombre, id_videojuego),
    CONSTRAINT fk_equipos_coach FOREIGN KEY (id_coach)
        REFERENCES usuarios (id_usuario),
    CONSTRAINT fk_equipos_videojuego FOREIGN KEY (id_videojuego)
        REFERENCES videojuegos (id_videojuego)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. MIEMBROS_EQUIPO --------------------------------------------------
CREATE TABLE IF NOT EXISTS miembros_equipo (
    id_miembro     BIGINT   NOT NULL AUTO_INCREMENT,
    fecha_ingreso  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    activo         BOOLEAN  NOT NULL DEFAULT TRUE,
    id_equipo      BIGINT   NOT NULL,
    id_jugador     BIGINT   NOT NULL,
    PRIMARY KEY (id_miembro),
    CONSTRAINT uq_miembros_equipo_jugador UNIQUE (id_equipo, id_jugador),
    CONSTRAINT fk_miembros_equipo FOREIGN KEY (id_equipo)
        REFERENCES equipos (id_equipo),
    CONSTRAINT fk_miembros_jugador FOREIGN KEY (id_jugador)
        REFERENCES usuarios (id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. INSCRIPCIONES ----------------------------------------------------
-- Individual: id_jugador lleno / Por equipos: id_equipo lleno. Nunca ambos.
-- Los UNIQUE permiten varios NULL, así que no estorban entre modalidades.
CREATE TABLE IF NOT EXISTS inscripciones (
    id_inscripcion  BIGINT      NOT NULL AUTO_INCREMENT,
    fecha_registro  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado          VARCHAR(15) NOT NULL DEFAULT 'PENDIENTE',
    id_torneo       BIGINT      NOT NULL,
    id_jugador      BIGINT      NULL,
    id_equipo       BIGINT      NULL,
    PRIMARY KEY (id_inscripcion),
    CONSTRAINT uq_inscripciones_torneo_jugador UNIQUE (id_torneo, id_jugador),
    CONSTRAINT uq_inscripciones_torneo_equipo  UNIQUE (id_torneo, id_equipo),
    CONSTRAINT ck_inscripciones_estado CHECK (estado IN
        ('PENDIENTE','APROBADA','RECHAZADA')),
    CONSTRAINT ck_inscripciones_jugador_o_equipo CHECK (
        (id_jugador IS NOT NULL AND id_equipo IS NULL) OR
        (id_jugador IS NULL AND id_equipo IS NOT NULL)),
    CONSTRAINT fk_inscripciones_torneo FOREIGN KEY (id_torneo)
        REFERENCES torneos (id_torneo),
    CONSTRAINT fk_inscripciones_jugador FOREIGN KEY (id_jugador)
        REFERENCES usuarios (id_usuario),
    CONSTRAINT fk_inscripciones_equipo FOREIGN KEY (id_equipo)
        REFERENCES equipos (id_equipo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. PARTIDAS ---------------------------------------------------------
CREATE TABLE IF NOT EXISTS partidas (
    id_partida               BIGINT       NOT NULL AUTO_INCREMENT,
    ronda                    INT          NOT NULL,
    fecha_hora               DATETIME     NULL,
    puntaje_a                INT          NULL,
    puntaje_b                INT          NULL,
    estado                   VARCHAR(15)  NOT NULL DEFAULT 'PROGRAMADA',
    motivo_anulacion         VARCHAR(255) NULL,
    id_torneo                BIGINT       NOT NULL,
    id_inscripcion_a         BIGINT       NOT NULL,
    id_inscripcion_b         BIGINT       NOT NULL,
    id_ganador               BIGINT       NULL,
    id_organizador_registro  BIGINT       NULL,
    PRIMARY KEY (id_partida),
    CONSTRAINT ck_partidas_estado CHECK (estado IN
        ('PROGRAMADA','JUGADA','ANULADA')),
    CONSTRAINT ck_partidas_ronda CHECK (ronda >= 1),
    CONSTRAINT ck_partidas_rivales CHECK (id_inscripcion_a <> id_inscripcion_b),
    CONSTRAINT ck_partidas_puntajes CHECK (
        (puntaje_a IS NULL OR puntaje_a >= 0) AND
        (puntaje_b IS NULL OR puntaje_b >= 0)),
    CONSTRAINT fk_partidas_torneo FOREIGN KEY (id_torneo)
        REFERENCES torneos (id_torneo),
    CONSTRAINT fk_partidas_insc_a FOREIGN KEY (id_inscripcion_a)
        REFERENCES inscripciones (id_inscripcion),
    CONSTRAINT fk_partidas_insc_b FOREIGN KEY (id_inscripcion_b)
        REFERENCES inscripciones (id_inscripcion),
    CONSTRAINT fk_partidas_ganador FOREIGN KEY (id_ganador)
        REFERENCES inscripciones (id_inscripcion),
    CONSTRAINT fk_partidas_organizador FOREIGN KEY (id_organizador_registro)
        REFERENCES usuarios (id_usuario),
    INDEX idx_partidas_torneo_ronda (id_torneo, ronda)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. PARTICIPACIONES_PARTIDA (fuente de las estadísticas) -------------
CREATE TABLE IF NOT EXISTS participaciones_partida (
    id_participacion    BIGINT      NOT NULL AUTO_INCREMENT,
    puntaje_individual  INT         NOT NULL DEFAULT 0,
    resultado           VARCHAR(10) NOT NULL,
    id_partida          BIGINT      NOT NULL,
    id_jugador          BIGINT      NOT NULL,
    PRIMARY KEY (id_participacion),
    CONSTRAINT uq_participacion_partida_jugador UNIQUE (id_partida, id_jugador),
    CONSTRAINT ck_participacion_resultado CHECK (resultado IN ('VICTORIA','DERROTA')),
    CONSTRAINT ck_participacion_puntaje CHECK (puntaje_individual >= 0),
    CONSTRAINT fk_participacion_partida FOREIGN KEY (id_partida)
        REFERENCES partidas (id_partida),
    CONSTRAINT fk_participacion_jugador FOREIGN KEY (id_jugador)
        REFERENCES usuarios (id_usuario),
    INDEX idx_participacion_jugador (id_jugador)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
