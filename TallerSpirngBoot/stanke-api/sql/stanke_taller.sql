-- =====================================================================
-- Stanke · Taller Spring Boot (Sesión 2) · Parte 2.2
-- Caso de uso RF-06: Comprar un videojuego
-- Tablas: usuario, videojuego (principal), compra
--
-- Base nueva:   CREATE DATABASE stanke_taller;
-- Ejecutar este script completo sobre stanke_taller (pgAdmin o psql).
--
-- Es un subconjunto de SegundaEntrega/sql/01_create.sql y 02_datos.sql.
-- Única diferencia: aquí videojuego NO tiene desarrollador_id, porque la
-- tabla desarrollador no hace parte de este caso de uso. En el modelo
-- completo esa columna es FK a desarrollador(id) (RN-06).
-- =====================================================================

DROP PROCEDURE IF EXISTS pr_comprar_videojuego(BIGINT, BIGINT, BIGINT);
DROP TABLE IF EXISTS compra     CASCADE;
DROP TABLE IF EXISTS videojuego CASCADE;
DROP TABLE IF EXISTS usuario    CASCADE;

-- ---------------------------------------------------------------------
-- Usuarios de la plataforma
-- ---------------------------------------------------------------------
CREATE TABLE usuario (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,           -- RN-01
    nombre          VARCHAR(120)  NOT NULL,
    correo          VARCHAR(254)  NOT NULL,
    contrasena_hash VARCHAR(255)  NOT NULL,
    rol             VARCHAR(20)   NOT NULL,
    estado          VARCHAR(20)   NOT NULL DEFAULT 'activo',
    fecha_registro  TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    saldo           NUMERIC(12,2) NOT NULL DEFAULT 0,
    CONSTRAINT uq_usuario_correo UNIQUE (correo),                                -- RN-02
    CONSTRAINT ck_usuario_rol    CHECK (rol IN ('jugador', 'desarrollador', 'administrador')), -- RN-03
    CONSTRAINT ck_usuario_estado CHECK (estado IN ('activo', 'suspendido')),
    CONSTRAINT ck_usuario_saldo  CHECK (saldo >= 0)                              -- RN-04
);

-- ---------------------------------------------------------------------
-- Catálogo de videojuegos (tabla principal del caso de uso)
-- ---------------------------------------------------------------------
CREATE TABLE videojuego (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,         -- RN-01
    titulo            VARCHAR(200)  NOT NULL,
    descripcion       TEXT,
    precio            NUMERIC(12,2) NOT NULL DEFAULT 0,
    fecha_lanzamiento DATE,
    estado            VARCHAR(20)   NOT NULL DEFAULT 'pendiente',               -- RN-07
    CONSTRAINT ck_videojuego_precio CHECK (precio >= 0),                        -- RN-05
    CONSTRAINT ck_videojuego_estado
        CHECK (estado IN ('pendiente', 'publicado', 'retirado')),               -- RN-07
    CONSTRAINT uq_videojuego_titulo UNIQUE (titulo)
);

-- ---------------------------------------------------------------------
-- Compras: un jugador compra un videojuego
-- ---------------------------------------------------------------------
CREATE TABLE compra (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,             -- RN-01
    usuario_id    BIGINT        NOT NULL,
    videojuego_id BIGINT        NOT NULL,
    fecha         TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    monto         NUMERIC(12,2) NOT NULL,
    estado        VARCHAR(20)   NOT NULL DEFAULT 'completada',
    CONSTRAINT ck_compra_monto  CHECK (monto >= 0),
    CONSTRAINT ck_compra_estado CHECK (estado IN ('completada', 'reembolsada')),
    CONSTRAINT fk_compra_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE RESTRICT,
    CONSTRAINT fk_compra_videojuego
        FOREIGN KEY (videojuego_id) REFERENCES videojuego(id) ON DELETE RESTRICT
);

CREATE INDEX ix_compra_usuario    ON compra (usuario_id);
CREATE INDEX ix_compra_videojuego ON compra (videojuego_id);

-- =====================================================================
-- DATOS DE PRUEBA (tomados de 02_datos.sql)
-- =====================================================================
INSERT INTO usuario (nombre, correo, contrasena_hash, rol, estado, fecha_registro, saldo) VALUES
('Laura Castaño Méndez',    'laura.castano@stanke.co',    '$2b$12$bQy79C9Xn/Exh16v2uXxluyqYOMV59gt8cueaLthjJ/IEByY47j16', 'administrador', 'activo',     '2025-01-10 08:00:00-05',  0.00), -- 1
('Carlos Pérez Rojas',      'carlos.perez@gmail.com',     '$2b$12$iGQbk5kfOUrvOjTlLEinXuJG4l7js3QpdxJXjJBXRKm/6Uns4Isoa', 'jugador',       'activo',     '2025-04-02 19:10:00-05', 85.50), -- 2
('Ana María Gómez',         'anamaria.gomez@hotmail.com', '$2b$12$f0hS0h8IpbuG4oBYLXsV9esnar1JFqzciVWUwsaXFkh35VpkewZyy', 'jugador',       'activo',     '2025-04-15 20:45:00-05', 42.00), -- 3
('Sofía Martínez Díaz',     'sofia.martinez@gmail.com',   '$2b$12$WiFxHxk8blWWCvwrQZaYKeIZNtfdOYynrUlt9cQaof9UblJA5yAje', 'jugador',       'activo',     '2025-06-22 18:25:00-05', 15.30), -- 4
('Juliana Ospina Cárdenas', 'juliana.ospina@gmail.com',   '$2b$12$hapaCHh1UlhqW6rIsGY9KudPUIuvbNhUpHIXMQDYNIST96kgZgIUu', 'jugador',       'suspendido', '2026-03-07 10:40:00-05', 30.00); -- 5

INSERT INTO videojuego (titulo, descripcion, precio, fecha_lanzamiento, estado) VALUES
('Chronos Odyssey',       'RPG de acción ambientado en un mundo que se desmorona por anomalías temporales.',         39.99, '2024-05-12', 'publicado'), -- 1
('Neon Cyberpunk Runner', 'Carreras y parkour a toda velocidad en una ciudad distópica iluminada por neón.',         19.99, '2025-01-15', 'publicado'), -- 2
('The Last Alchemist',    'Aventura de puzles y alquimia en mazmorras antiguas.',                                     14.99, '2023-11-20', 'publicado'), -- 3
('Echoes of the Deep',    'Terror psicológico en una estación de investigación en el fondo del océano.',             24.99, '2025-09-05', 'publicado'), -- 4
('Mechs of Titan',        'Combate de robots gigantes en las lunas de Saturno. En revisión antes de su publicación.', 44.99, '2026-12-01', 'pendiente'); -- 5

INSERT INTO compra (usuario_id, videojuego_id, fecha, monto, estado) VALUES
(2, 1, '2025-12-02 19:15:00-05', 39.99, 'completada'),  -- 1
(3, 3, '2025-12-10 10:30:00-05', 14.99, 'completada'),  -- 2
(4, 2, '2025-12-22 16:05:00-05', 13.99, 'completada'),  -- 3 (con descuento de Navidad)
(2, 4, '2026-02-01 21:00:00-05', 24.99, 'reembolsada'); -- 4

-- =====================================================================
-- RETO 2.6 · Procedimiento del caso de uso (versión reducida de
-- pr_comprar_videojuego de 03_procedimientos_triggers.sql: sin
-- promociones, biblioteca ni lista de deseos).
-- Cada RAISE EXCEPTION llega a Java con SQLSTATE P0001 → 400.
-- =====================================================================
CREATE OR REPLACE PROCEDURE pr_comprar_videojuego(
    p_usuario_id    BIGINT,
    p_videojuego_id BIGINT,
    INOUT p_compra_id BIGINT DEFAULT NULL
)
LANGUAGE plpgsql AS $$
DECLARE
    v_rol        VARCHAR(20);
    v_estado_usr VARCHAR(20);
    v_saldo      NUMERIC(12,2);
    v_titulo     VARCHAR(200);
    v_precio     NUMERIC(12,2);
    v_estado_vj  VARCHAR(20);
BEGIN
    -- 1. El jugador existe, es jugador y está activo (bloquea su fila: FOR UPDATE)
    SELECT rol, estado, saldo INTO v_rol, v_estado_usr, v_saldo
      FROM usuario
     WHERE id = p_usuario_id
       FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'El usuario % no existe', p_usuario_id;
    END IF;
    IF v_rol <> 'jugador' THEN
        RAISE EXCEPTION 'El usuario % tiene rol % y solo los jugadores pueden comprar videojuegos',
              p_usuario_id, v_rol;
    END IF;
    IF v_estado_usr <> 'activo' THEN
        RAISE EXCEPTION 'La cuenta del usuario % está suspendida: no puede comprar videojuegos',
              p_usuario_id;
    END IF;

    -- 2. El videojuego existe y está publicado (RN-12)
    SELECT titulo, precio, estado INTO v_titulo, v_precio, v_estado_vj
      FROM videojuego
     WHERE id = p_videojuego_id
       FOR SHARE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'El videojuego % no existe', p_videojuego_id;
    END IF;
    IF v_estado_vj <> 'publicado' THEN
        RAISE EXCEPTION 'El videojuego "%" no está a la venta: su estado es %', v_titulo, v_estado_vj;
    END IF;

    -- 3. No lo ha comprado antes (RN-13)
    IF EXISTS (SELECT 1 FROM compra
                WHERE usuario_id = p_usuario_id
                  AND videojuego_id = p_videojuego_id
                  AND estado = 'completada') THEN
        RAISE EXCEPTION 'El usuario % ya compró "%"', p_usuario_id, v_titulo;
    END IF;

    -- 4. Le alcanza el saldo (RN-04)
    IF v_saldo < v_precio THEN
        RAISE EXCEPTION 'Saldo insuficiente: el usuario % tiene % y "%" cuesta %',
              p_usuario_id, v_saldo, v_titulo, v_precio;
    END IF;

    -- 5. Descuenta el saldo y registra la compra (todo o nada)
    UPDATE usuario
       SET saldo = saldo - v_precio
     WHERE id = p_usuario_id;

    INSERT INTO compra (usuario_id, videojuego_id, monto)
    VALUES (p_usuario_id, p_videojuego_id, v_precio)
    RETURNING id INTO p_compra_id;
END; $$;
