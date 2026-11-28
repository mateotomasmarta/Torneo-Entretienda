-- =====================================================================
-- V1: esquema inicial del Torneo Entretienda Lairen
-- Nunca editar esta migración una vez aplicada: cada cambio va en V2, V3...
-- =====================================================================

-- ---------------------------------------------------------------------
-- Tiendas (fijas, se insertan acá)
-- ---------------------------------------------------------------------
CREATE TABLE tienda (
    id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre  VARCHAR(60) NOT NULL UNIQUE,
    regla   VARCHAR(20) NOT NULL UNIQUE
            CONSTRAINT ck_tienda_regla CHECK (regla IN ('DEALERS', 'ANTIGUA', 'CITADEL'))
);

INSERT INTO tienda (nombre, regla) VALUES
    ('Magic Dealers', 'DEALERS'),
    ('Antigua',       'ANTIGUA'),
    ('Card Citadel',  'CITADEL');

-- ---------------------------------------------------------------------
-- Usuarios admin (se crean al arrancar desde variables de entorno, T7)
-- ---------------------------------------------------------------------
CREATE TABLE usuario (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username       VARCHAR(50)  NOT NULL UNIQUE,
    password_hash  VARCHAR(100) NOT NULL
);

-- ---------------------------------------------------------------------
-- Semanas: grupo de 3 fechas, una por tienda
-- ---------------------------------------------------------------------
CREATE TABLE semana (
    id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    numero  INTEGER NOT NULL UNIQUE
            CONSTRAINT ck_semana_numero CHECK (numero > 0)
);

-- ---------------------------------------------------------------------
-- Fechas: un torneo de TopDeck en una tienda, o una fecha NO_JUGADA
-- ---------------------------------------------------------------------
CREATE TABLE fecha (
    id                     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tid                    VARCHAR(100) UNIQUE,  -- null solo si NO_JUGADA
    tienda_id              BIGINT NOT NULL REFERENCES tienda (id),
    semana_id              BIGINT NOT NULL REFERENCES semana (id),
    dia                    DATE,
    estado                 VARCHAR(20) NOT NULL
                           CONSTRAINT ck_fecha_estado
                           CHECK (estado IN ('PROXIMA', 'EN_CURSO', 'TERMINADA', 'NO_JUGADA')),
    definitiva             BOOLEAN NOT NULL DEFAULT FALSE,
    cargada_por_id         BIGINT REFERENCES usuario (id) ON DELETE SET NULL,
    ultima_sincronizacion  TIMESTAMPTZ,

    -- una sola fecha por tienda en cada semana
    CONSTRAINT uq_fecha_semana_tienda UNIQUE (semana_id, tienda_id),
    -- las fechas no jugadas no tienen torneo en TopDeck, y las demás sí
    CONSTRAINT ck_fecha_tid_no_jugada CHECK ((estado = 'NO_JUGADA') = (tid IS NULL))
);

CREATE INDEX ix_fecha_tienda ON fecha (tienda_id);
CREATE INDEX ix_fecha_estado ON fecha (estado);

-- ---------------------------------------------------------------------
-- Jugadores: identificados por su ID de TopDeck
-- ---------------------------------------------------------------------
CREATE TABLE jugador (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    topdeck_id   VARCHAR(100) NOT NULL UNIQUE,
    nombre       VARCHAR(200) NOT NULL,
    unido_a_id   BIGINT REFERENCES jugador (id),  -- merge: se trata como este jugador

    CONSTRAINT ck_jugador_no_unido_a_si_mismo CHECK (unido_a_id IS NULL OR unido_a_id <> id)
);

CREATE INDEX ix_jugador_unido_a ON jugador (unido_a_id);

-- ---------------------------------------------------------------------
-- Resultados de cada fecha (sale de /standings). Base de todas las tablas.
-- ---------------------------------------------------------------------
CREATE TABLE resultado_fecha (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    fecha_id       BIGINT NOT NULL REFERENCES fecha (id) ON DELETE CASCADE,
    jugador_id     BIGINT NOT NULL REFERENCES jugador (id),
    posicion       INTEGER NOT NULL CONSTRAINT ck_resultado_posicion CHECK (posicion > 0),
    puntos         INTEGER NOT NULL,
    dato_oponente  NUMERIC(7, 4),
    provisorio     BOOLEAN NOT NULL,

    CONSTRAINT uq_resultado_fecha_jugador UNIQUE (fecha_id, jugador_id)
);

CREATE INDEX ix_resultado_jugador ON resultado_fecha (jugador_id);

-- ---------------------------------------------------------------------
-- Partidos (sale de /rounds). Historial y cara a cara.
--   jugador_b_id null = bye; ganador_id null = empate
-- ---------------------------------------------------------------------
CREATE TABLE partido (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    fecha_id      BIGINT NOT NULL REFERENCES fecha (id) ON DELETE CASCADE,
    ronda         INTEGER NOT NULL CONSTRAINT ck_partido_ronda CHECK (ronda > 0),
    jugador_a_id  BIGINT NOT NULL REFERENCES jugador (id),
    jugador_b_id  BIGINT REFERENCES jugador (id),
    ganador_id    BIGINT REFERENCES jugador (id),
    provisorio    BOOLEAN NOT NULL,

    CONSTRAINT ck_partido_rivales_distintos CHECK (jugador_b_id IS NULL OR jugador_b_id <> jugador_a_id),
    CONSTRAINT ck_partido_ganador_es_jugador
        CHECK (ganador_id IS NULL OR ganador_id = jugador_a_id OR ganador_id = jugador_b_id)
);

CREATE INDEX ix_partido_fecha     ON partido (fecha_id);
CREATE INDEX ix_partido_jugador_a ON partido (jugador_a_id);
CREATE INDEX ix_partido_jugador_b ON partido (jugador_b_id);
