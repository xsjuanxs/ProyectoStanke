-- =====================================================================
-- Stanke · 04_vistas_subconsultas.sql · Vistas (R6) y subconsultas (R5)
-- Se ejecuta después de 03_procedimientos_triggers.sql. Se puede volver
-- a ejecutar: usa CREATE OR REPLACE.
--
-- Vistas (todas con JOIN, usadas por la API)
--   v_catalogo           GET /catalogo                 catálogo con precio vigente
--   v_top_vendidos       GET /catalogo/top-vendidos    ranking de ventas
--   v_compras_detalle    GET /compras, /usuarios/{id}/compras
--   v_biblioteca_jugador GET /usuarios/{id}/biblioteca
--
-- Funciones con subconsulta
--   fn_buscar_videojuegos  GET /catalogo/buscar          (EXISTS en WHERE)
--   fn_recomendaciones     GET /usuarios/{id}/recomendaciones (IN + NOT EXISTS)
--   fn_jugadores_sobre_promedio GET /usuarios/top-compradores (subconsulta en FROM y en WHERE)
-- =====================================================================


-- =====================================================================
-- VISTAS
-- =====================================================================

-- ---------------------------------------------------------------------
-- VISTA: v_catalogo
-- Qué simplifica: una fila por videojuego con el nombre del estudio
-- (JOIN desarrollador), sus géneros en texto (JOIN videojuego_genero +
-- genero), la mejor promoción vigente, el precio a pagar hoy, la
-- calificación promedio y las copias vendidas. Sin la vista, la API
-- tendría que repetir 4 JOIN y 3 agregaciones en cada consulta.
-- Usada por: GET /catalogo y la pestaña Catálogo / Comprar de la interfaz.
-- ---------------------------------------------------------------------
CREATE OR REPLACE VIEW v_catalogo AS
SELECT v.id,
       v.titulo,
       v.descripcion,
       d.id                                         AS desarrollador_id,
       d.nombre                                     AS desarrollador,
       v.estado,
       v.fecha_lanzamiento,
       -- Géneros del juego en una sola cadena: "Acción, RPG"
       coalesce(string_agg(g.nombre, ', ' ORDER BY g.nombre), '')  AS generos,
       v.precio,
       -- Subconsulta escalar (SELECT): mayor descuento de las promociones
       -- vigentes HOY que incluyen el juego; 0 si no hay ninguna.
       coalesce((SELECT max(p.descuento)
                   FROM promocion p
                   JOIN promocion_videojuego pv ON pv.promocion_id = p.id
                  WHERE pv.videojuego_id = v.id
                    AND now() BETWEEN p.fecha_inicio AND p.fecha_fin), 0) AS descuento,
       -- Precio que pagaría un jugador ahora (misma fórmula que pr_comprar_videojuego)
       round(v.precio * (1 - coalesce((SELECT max(p.descuento)
                                          FROM promocion p
                                          JOIN promocion_videojuego pv ON pv.promocion_id = p.id
                                         WHERE pv.videojuego_id = v.id
                                           AND now() BETWEEN p.fecha_inicio AND p.fecha_fin), 0) / 100), 2)
                                                    AS precio_vigente,
       -- Subconsultas escalares: promedio y número de reseñas del juego
       (SELECT round(avg(r.calificacion), 2) FROM resena r WHERE r.videojuego_id = v.id) AS calificacion,
       (SELECT count(*)                      FROM resena r WHERE r.videojuego_id = v.id) AS num_resenas,
       -- Copias vendidas (solo compras completadas, no reembolsadas)
       (SELECT count(*) FROM compra c
         WHERE c.videojuego_id = v.id AND c.estado = 'completada')                     AS copias_vendidas
  FROM videojuego v
  JOIN desarrollador d          ON d.id = v.desarrollador_id
  LEFT JOIN videojuego_genero vg ON vg.videojuego_id = v.id
  LEFT JOIN genero g             ON g.id = vg.genero_id
 GROUP BY v.id, d.id, d.nombre;

-- ---------------------------------------------------------------------
-- VISTA: v_top_vendidos
-- Qué simplifica: ranking de juegos por copias vendidas e ingresos
-- (JOIN compra + videojuego + desarrollador). Solo cuenta compras
-- completadas; los reembolsos no suman. RANK() da la posición.
-- Usada por: GET /catalogo/top-vendidos (la API pide los 10 primeros).
-- ---------------------------------------------------------------------
CREATE OR REPLACE VIEW v_top_vendidos AS
SELECT rank() OVER (ORDER BY count(c.id) DESC, sum(c.monto) DESC) AS posicion,
       v.id                    AS videojuego_id,
       v.titulo,
       d.nombre                AS desarrollador,
       count(c.id)             AS copias_vendidas,
       sum(c.monto)::NUMERIC(12,2) AS ingresos
  FROM compra c
  JOIN videojuego v    ON v.id = c.videojuego_id
  JOIN desarrollador d ON d.id = v.desarrollador_id
 WHERE c.estado = 'completada'
 GROUP BY v.id, v.titulo, d.nombre;

-- ---------------------------------------------------------------------
-- VISTA: v_compras_detalle
-- Qué simplifica: cada compra con el nombre del jugador y el título del
-- juego (JOIN usuario + videojuego), y si todavía se puede reembolsar
-- (completada y de hace menos de 14 días, igual que pr_reembolsar_compra).
-- Usada por: GET /compras, GET /compras/{id}, GET /usuarios/{id}/compras.
-- ---------------------------------------------------------------------
CREATE OR REPLACE VIEW v_compras_detalle AS
SELECT c.id,
       c.usuario_id,
       u.nombre      AS usuario,
       c.videojuego_id,
       v.titulo      AS videojuego,
       c.fecha,
       c.monto,
       c.estado,
       (c.estado = 'completada' AND c.fecha >= now() - INTERVAL '14 days') AS reembolsable
  FROM compra c
  JOIN usuario u    ON u.id = c.usuario_id
  JOIN videojuego v ON v.id = c.videojuego_id;

-- ---------------------------------------------------------------------
-- VISTA: v_biblioteca_jugador
-- Qué simplifica: los juegos que posee cada jugador, con título, estudio
-- y la calificación que él mismo le dio (JOIN biblioteca + videojuego +
-- desarrollador y LEFT JOIN resena).
-- Usada por: GET /usuarios/{id}/biblioteca.
-- ---------------------------------------------------------------------
CREATE OR REPLACE VIEW v_biblioteca_jugador AS
SELECT b.usuario_id,
       b.videojuego_id,
       v.titulo,
       d.nombre           AS desarrollador,
       b.fecha_adquisicion,
       r.calificacion     AS mi_calificacion
  FROM biblioteca b
  JOIN videojuego v    ON v.id = b.videojuego_id
  JOIN desarrollador d ON d.id = v.desarrollador_id
  LEFT JOIN resena r   ON r.usuario_id = b.usuario_id
                      AND r.videojuego_id = b.videojuego_id;


-- =====================================================================
-- FUNCIONES CON SUBCONSULTA
-- =====================================================================

-- ---------------------------------------------------------------------
-- SUBCONSULTA: fn_buscar_videojuegos  (RF-05 · buscar en el catálogo)
-- Cuándo se ejecuta: GET /catalogo/buscar?texto=&generoId=&precioMax=
-- Qué hace: devuelve las filas de v_catalogo publicadas que cumplen los
--   filtros. Cada filtro es opcional (NULL = no filtrar).
--   · texto: contenido en el título o el estudio (ILIKE).
--   · género: subconsulta correlacionada EXISTS en el WHERE: el juego
--     tiene al menos una fila en videojuego_genero con ese género. Se usa
--     EXISTS y no un JOIN para no duplicar el juego ni perder sus otros
--     géneros en la columna "generos".
--   · precio máximo: sobre el precio vigente (con promoción).
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_buscar_videojuegos(
    p_texto      TEXT,
    p_genero_id  BIGINT,
    p_precio_max NUMERIC
)
RETURNS SETOF v_catalogo
LANGUAGE sql STABLE AS $$
    SELECT c.*
      FROM v_catalogo c
     WHERE c.estado = 'publicado'
       AND (p_texto IS NULL
            OR c.titulo       ILIKE '%' || p_texto || '%'
            OR c.desarrollador ILIKE '%' || p_texto || '%')
       -- Subconsulta EXISTS correlacionada con la fila c
       AND (p_genero_id IS NULL
            OR EXISTS (SELECT 1
                         FROM videojuego_genero vg
                        WHERE vg.videojuego_id = c.id
                          AND vg.genero_id = p_genero_id))
       AND (p_precio_max IS NULL OR c.precio_vigente <= p_precio_max)
     ORDER BY c.titulo;
$$;

-- ---------------------------------------------------------------------
-- SUBCONSULTA: fn_recomendaciones  (recomendaciones al jugador)
-- Cuándo se ejecuta: GET /usuarios/{id}/recomendaciones
-- Qué hace: recomienda juegos publicados que el jugador NO tiene y que
--   comparten género con los que SÍ tiene. Dos subconsultas en el WHERE:
--   1) IN: los géneros de los juegos de su biblioteca.
--   2) NOT EXISTS: excluye los juegos que ya posee.
--   Ordena por calificación promedio y ventas.
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_recomendaciones(p_usuario_id BIGINT)
RETURNS SETOF v_catalogo
LANGUAGE sql STABLE AS $$
    SELECT c.*
      FROM v_catalogo c
     WHERE c.estado = 'publicado'
       -- 1) El juego tiene algún género de los que el jugador ya juega
       AND c.id IN (SELECT vg.videojuego_id
                      FROM videojuego_genero vg
                     WHERE vg.genero_id IN (SELECT vg2.genero_id
                                              FROM biblioteca b
                                              JOIN videojuego_genero vg2
                                                ON vg2.videojuego_id = b.videojuego_id
                                             WHERE b.usuario_id = p_usuario_id))
       -- 2) Y todavía no está en su biblioteca
       AND NOT EXISTS (SELECT 1
                         FROM biblioteca b
                        WHERE b.usuario_id = p_usuario_id
                          AND b.videojuego_id = c.id)
     ORDER BY c.calificacion DESC NULLS LAST, c.copias_vendidas DESC, c.titulo;
$$;

-- ---------------------------------------------------------------------
-- SUBCONSULTA: fn_jugadores_sobre_promedio  (mejores clientes)
-- Cuándo se ejecuta: GET /usuarios/top-compradores
-- Qué hace: jugadores cuyo gasto total (compras completadas) es mayor
--   que el gasto promedio por jugador.
--   · Subconsulta en el FROM (tabla derivada "gastos"): total por jugador.
--   · Subconsulta en el WHERE: promedio de esos totales.
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_jugadores_sobre_promedio()
RETURNS TABLE (usuario_id BIGINT, nombre VARCHAR, compras BIGINT,
               total_gastado NUMERIC, promedio_general NUMERIC)
LANGUAGE sql STABLE AS $$
    SELECT u.id, u.nombre, gastos.compras, gastos.total,
           -- Subconsulta escalar: promedio de gasto entre todos los compradores
           (SELECT round(avg(t.total), 2)
              FROM (SELECT sum(monto) AS total FROM compra
                     WHERE estado = 'completada' GROUP BY usuario_id) t)
      FROM usuario u
      -- Subconsulta en el FROM: compras y gasto total de cada jugador
      JOIN (SELECT c.usuario_id, count(*) AS compras, sum(c.monto) AS total
              FROM compra c
             WHERE c.estado = 'completada'
             GROUP BY c.usuario_id) AS gastos
        ON gastos.usuario_id = u.id
     -- Subconsulta en el WHERE: solo quienes superan el promedio
     WHERE gastos.total > (SELECT avg(t.total)
                             FROM (SELECT sum(monto) AS total FROM compra
                                    WHERE estado = 'completada' GROUP BY usuario_id) t)
     ORDER BY gastos.total DESC;
$$;
