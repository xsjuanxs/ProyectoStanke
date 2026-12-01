-- =====================================================================
-- Stanke · 02_datos.sql · Datos de prueba
-- Se ejecuta completo después de 01_create.sql (y antes de 03).
--
-- Los datos son coherentes con las reglas de negocio aunque los triggers
-- todavía no existan cuando se cargan:
--   · cada compra 'completada' tiene su fila en biblioteca (RN-14);
--   · las compras reembolsadas no están en la biblioteca;
--   · las reseñas son solo de juegos que el jugador posee (RN-15);
--   · el monto de cada compra es el precio vigente en su fecha,
--     con el descuento de la promoción activa cuando aplica.
-- Los IDs se generan con IDENTITY en el orden de inserción.
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. USUARIO (15): 1 administrador, 5 cuentas de estudio, 9 jugadores
--    contrasena_hash: hashes bcrypt reales (costo 12)  -- RNF-01
--    Contraseña de todas las cuentas de prueba: stanke123 (para el login)
-- ---------------------------------------------------------------------
INSERT INTO usuario (nombre, correo, contrasena_hash, rol, estado, fecha_registro, saldo) VALUES
('Laura Castaño Méndez',     'laura.castano@stanke.co',        '$2a$12$Wna1CWttPqG1HUVAy11FKOhIeAN.qES1RQ3ojrQgV7Tgy9UmXEtti', 'administrador', 'activo',     '2025-01-10 08:00:00-05',   0.00), -- 1
('FromSoftware',             'fromsoftware@socios.stanke.co',    '$2a$12$j69xwFGsLqiaUVZ68jqpHu6zC3ygNHS6vQwT/VsFPeClNv1wVaq/a', 'desarrollador', 'activo',     '2025-01-20 10:15:00-05',   0.00), -- 2
('Valve',                    'valve@socios.stanke.co',         '$2a$12$Ps03j0gEAcoqG3.3pmv.wuBl8dcohbNnPMGJNaXvtjUe4MfVJOyLO', 'desarrollador', 'activo',     '2025-02-03 14:40:00-05',   0.00), -- 3
('Klei Entertainment',       'klei@socios.stanke.co',          '$2a$12$dTVLf0iARtE32KrGwpohrOqGvVwYP4kP6Mqj/vfnTO46iDBHpSGT2', 'desarrollador', 'activo',     '2025-02-17 09:05:00-05',   0.00), -- 4
('Paradox Interactive',      'paradox@socios.stanke.co',       '$2a$12$yDZOtR62pQ/Z931cS1nHyeou8eRswMbuVFRBn9M8KEe93j3W1ssxO', 'desarrollador', 'activo',     '2025-03-05 11:30:00-05',   0.00), -- 5
('Capcom',                   'capcom@socios.stanke.co',        '$2a$12$ZiJtf/1L4aBoz/NHmMA6VeuE/xTsYSP4iVVzwXDKm.ZJbIBtwagha', 'desarrollador', 'activo',     '2025-03-21 16:20:00-05',   0.00), -- 6
('Carlos Pérez Rojas',       'carlos.perez@gmail.com',         '$2a$12$4.ST1iUm0ffB.Gl7LHmWh.neV21AlWkdhzD.GdlkuvuLl4naC92Xq', 'jugador',       'activo',     '2025-04-02 19:10:00-05',  85.50), -- 7
('Ana María Gómez',          'anamaria.gomez@hotmail.com',     '$2a$12$bdJbuaaKNNTEkUeMWvhhqenm1I098JeKPEbtdRM0ibuF9qB3snBQe', 'jugador',       'activo',     '2025-04-15 20:45:00-05',  42.00), -- 8
('Luis Fernando Torres',     'lf.torres@outlook.com',          '$2a$12$z27XFKMOHZ9NImPt8cJLZuFgXOEGxurzh6gYRKcYn/nlG6ZlWbETe', 'jugador',       'activo',     '2025-05-09 12:00:00-05', 120.00), -- 9
('Sofía Martínez Díaz',      'sofia.martinez@gmail.com',       '$2a$12$8WF4kYFTjPoRPdBKcRw6/.kzZIkgCmgF8grJIL0yD3UaPSNdMJI82', 'jugador',       'activo',     '2025-06-22 18:25:00-05',  15.30), -- 10
('Daniel Herrera Cruz',      'daniel.herrera@yahoo.com',       '$2a$12$jQeqgx802U1mUuq8PFpV/evrTHAyEbp9vpwpHZEGfw4a97nUBzZEO', 'jugador',       'activo',     '2025-08-30 21:35:00-05',  60.00), -- 11
('Camila Restrepo Vélez',    'camila.restrepo@gmail.com',      '$2a$12$4sma3r972lfLakQ1/XGlk.U2thCkyYYKTFIts85q7xe9jx8cBNThm', 'jugador',       'activo',     '2025-10-11 15:50:00-05', 200.00), -- 12
('Mateo Salazar Quintero',   'mateo.salazar@outlook.com',      '$2a$12$oDcPc6ZbOB.ahzJJ8F..duO2IuhP.6o1nDOGYG14KKzyHWidWwsym', 'jugador',       'activo',     '2026-01-19 22:05:00-05',   5.25), -- 13
('Juliana Ospina Cárdenas',  'juliana.ospina@gmail.com',       '$2a$12$9JXYXXqbFOsB4ODFiAhEnegTBzAC3Dm4/NvgZ7jAFW9i4CG.R78CS', 'jugador',       'suspendido', '2026-03-07 10:40:00-05',  30.00), -- 14
('Sebastián Vargas León',    'sebastian.vargas@hotmail.com',   '$2a$12$COp85uP6QuqDnBjESJbijOC2vONLQApghjVHS8EiIBC5K.5mH0A02', 'jugador',       'activo',     '2026-06-14 17:15:00-05',  75.00); -- 15

-- ---------------------------------------------------------------------
-- 2. DESARROLLADOR (5): un perfil por cada cuenta con rol desarrollador
-- ---------------------------------------------------------------------
INSERT INTO desarrollador (usuario_id, nombre, pais, sitio_web) VALUES
(2, 'FromSoftware',             'Japón',          'https://www.fromsoftware.jp'),          -- 1
(3, 'Valve',                    'Estados Unidos', 'https://www.valvesoftware.com'),        -- 2
(4, 'Klei Entertainment',       'Canadá',         'https://www.klei.com'),                 -- 3
(5, 'Paradox Interactive',      'Suecia',         'https://www.paradoxinteractive.com'),   -- 4
(6, 'Capcom',                   'Japón',          'https://www.capcom.com');               -- 5

-- ---------------------------------------------------------------------
-- 3. GENERO (8)
-- ---------------------------------------------------------------------
INSERT INTO genero (nombre, descripcion) VALUES
('Acción',     'Juegos enfocados en el combate rápido, los reflejos y los desafíos dinámicos.'),          -- 1
('RPG',        'Juegos de rol en los que el jugador controla el desarrollo y las estadísticas de su personaje.'), -- 2
('Estrategia', 'Juegos que exigen planificación táctica, militar o de gestión de recursos.'),             -- 3
('Terror',     'Juegos diseñados para generar tensión, miedo y una atmósfera opresiva.'),                 -- 4
('Indie',      'Juegos independientes creados por estudios pequeños.'),                                    -- 5
('Aventura',   'Juegos centrados en la exploración, la narrativa y la resolución de enigmas.'),            -- 6
('Carreras',   'Juegos de conducción y competencia de velocidad.'),                                        -- 7
('Simulación', 'Juegos que recrean actividades reales como la agricultura, la gestión o el transporte.'); -- 8

-- ---------------------------------------------------------------------
-- 4. VIDEOJUEGO (11): 9 publicados, 1 pendiente y 1 retirado
--    Juegos reales de Steam (títulos, descripciones y fechas de
--    lanzamiento); los precios son los de la tienda Stanke.
-- ---------------------------------------------------------------------
INSERT INTO videojuego (desarrollador_id, titulo, descripcion, precio, fecha_lanzamiento, estado) VALUES
(1, 'ELDEN RING',             'Explora las Tierras Intermedias, un vasto mundo de fantasía oscura lleno de mazmorras, jefes colosales y secretos. Combate cuerpo a cuerpo exigente, magia y libertad total para construir tu personaje.', 39.99, '2022-02-25', 'publicado'), -- 1
(2, 'Portal 2',               'Resuelve rompecabezas físicos con una pistola de portales en un laboratorio controlado por una IA sarcástica. Incluye una campaña cooperativa para dos jugadores.',                         19.99, '2011-04-18', 'publicado'), -- 2
(3, 'Don''t Starve Together', 'Sobrevive en un mundo extraño y peligroso con estética de cuento gótico. Recolecta, cocina, gestiona la cordura y prepárate para inviernos crueles junto a otros jugadores.',               14.99, '2016-04-21', 'publicado'), -- 3
(4, 'Stellaris',              'Explora una galaxia llena de maravillas, crea tu propia especie alienígena y gobierna un imperio interestelar con diplomacia, investigación y guerra espacial.',                             49.99, '2016-05-09', 'publicado'), -- 4
(5, 'Resident Evil 2',        'Leon y Claire intentan escapar de Raccoon City durante un brote zombi. Survival horror con munición escasa, puzles en la comisaría y la persecución implacable del Tyrant.',                24.99, '2019-01-25', 'publicado'), -- 5
(1, 'DARK SOULS III',         'Un reino en ruinas al borde del fin del mundo. Enfrenta enemigos y jefes implacables donde cada muerte enseña algo. Combate táctico basado en la resistencia y el aprendizaje de patrones.',  9.99, '2016-04-11', 'publicado'), -- 6
(3, 'Oxygen Not Included',    'Gestiona una colonia espacial dentro de un asteroide. Controla el oxígeno, la temperatura, los gases y los líquidos con sistemas físicos detallados para mantener vivos a tus duplicantes.',  12.99, '2019-07-30', 'publicado'), -- 7
(2, 'Half-Life 2',            'Gordon Freeman lucha contra el régimen alienígena de la Alianza en Ciudad 17. Shooter narrativo con puzles basados en física y la famosa pistola de gravedad.',                           29.99, '2004-11-16', 'publicado'), -- 8
(5, 'Monster Hunter: World',  'Caza monstruos gigantescos en ecosistemas vivos. Estudia a cada criatura, prepara tu equipo con sus materiales y combate en grupo con armas pesadas y combos.',                           34.99, '2018-08-09', 'publicado'), -- 9
(4, 'Crusader Kings III',     'Dirige una dinastía medieval a lo largo de generaciones. Intrigas, matrimonios, herencias, traiciones y guerras. En revisión antes de su publicación en Stanke.',                            44.99, '2020-09-01', 'pendiente'), -- 10
(2, 'Dota 2',                 'MOBA gratuito de dos equipos de cinco héroes. Retirado del catálogo de Stanke: ahora se distribuye solo en la tienda de Valve.',                                                            0.00, '2013-07-09', 'retirado');  -- 11

-- ---------------------------------------------------------------------
-- 5. VIDEOJUEGO_GENERO (18): todo videojuego tiene al menos un género
-- ---------------------------------------------------------------------
INSERT INTO videojuego_genero (videojuego_id, genero_id) VALUES
(1, 2), (1, 6),      -- ELDEN RING: RPG, Aventura
(2, 6), (2, 1),      -- Portal 2: Aventura, Acción
(3, 5), (3, 6),      -- Don't Starve Together: Indie, Aventura
(4, 3),              -- Stellaris: Estrategia
(5, 4), (5, 6),      -- Resident Evil 2: Terror, Aventura
(6, 2), (6, 1),      -- DARK SOULS III: RPG, Acción
(7, 8), (7, 5),      -- Oxygen Not Included: Simulación, Indie
(8, 1),              -- Half-Life 2: Acción
(9, 1), (9, 2),      -- Monster Hunter: World: Acción, RPG
(10, 3),             -- Crusader Kings III: Estrategia
(11, 3);             -- Dota 2: Estrategia

-- ---------------------------------------------------------------------
-- 6. IMAGEN_VIDEOJUEGO (22): por juego, la portada (orden 1) y el banner
--    (orden 2) publicados por Steam. La interfaz las carga en vivo.
-- ---------------------------------------------------------------------
INSERT INTO imagen_videojuego (videojuego_id, url, orden) VALUES
(1 , 'https://shared.steamstatic.com/store_item_assets/steam/apps/1245620/header.jpg', 1),
(1 , 'https://shared.steamstatic.com/store_item_assets/steam/apps/1245620/library_hero.jpg', 2),
(2 , 'https://shared.steamstatic.com/store_item_assets/steam/apps/620/header.jpg', 1),
(2 , 'https://shared.steamstatic.com/store_item_assets/steam/apps/620/library_hero.jpg', 2),
(3 , 'https://shared.steamstatic.com/store_item_assets/steam/apps/322330/header.jpg', 1),
(3 , 'https://shared.steamstatic.com/store_item_assets/steam/apps/322330/library_hero.jpg', 2),
(4 , 'https://shared.steamstatic.com/store_item_assets/steam/apps/281990/header.jpg', 1),
(4 , 'https://shared.steamstatic.com/store_item_assets/steam/apps/281990/library_hero.jpg', 2),
(5 , 'https://shared.steamstatic.com/store_item_assets/steam/apps/883710/header.jpg', 1),
(5 , 'https://shared.steamstatic.com/store_item_assets/steam/apps/883710/library_hero.jpg', 2),
(6 , 'https://shared.steamstatic.com/store_item_assets/steam/apps/374320/header.jpg', 1),
(6 , 'https://shared.steamstatic.com/store_item_assets/steam/apps/374320/library_hero.jpg', 2),
(7 , 'https://shared.steamstatic.com/store_item_assets/steam/apps/457140/header.jpg', 1),
(7 , 'https://shared.steamstatic.com/store_item_assets/steam/apps/457140/library_hero.jpg', 2),
(8 , 'https://shared.steamstatic.com/store_item_assets/steam/apps/220/header.jpg', 1),
(8 , 'https://shared.steamstatic.com/store_item_assets/steam/apps/220/library_hero.jpg', 2),
(9 , 'https://shared.steamstatic.com/store_item_assets/steam/apps/582010/header.jpg', 1),
(9 , 'https://shared.steamstatic.com/store_item_assets/steam/apps/582010/library_hero.jpg', 2),
(10, 'https://shared.steamstatic.com/store_item_assets/steam/apps/1158310/header.jpg', 1),
(10, 'https://shared.steamstatic.com/store_item_assets/steam/apps/1158310/library_hero.jpg', 2),
(11, 'https://shared.steamstatic.com/store_item_assets/steam/apps/570/header.jpg', 1),
(11, 'https://shared.steamstatic.com/store_item_assets/steam/apps/570/library_hero.jpg', 2);

-- ---------------------------------------------------------------------
-- 7. PROMOCION (6) y PROMOCION_VIDEOJUEGO (15)
-- ---------------------------------------------------------------------
INSERT INTO promocion (nombre, descuento, fecha_inicio, fecha_fin) VALUES
('Navidad Stanke 2025',      30.00, '2025-12-20 00:00:00-05', '2026-01-05 23:59:59-05'), -- 1
('Fin de Semana de Clásicos', 35.00, '2026-03-13 00:00:00-05', '2026-03-16 23:59:59-05'), -- 2
('Rebajas de Verano 2026',   20.00, '2026-06-20 00:00:00-05', '2026-07-05 23:59:59-05'), -- 3
('Halloween de Terror',      40.00, '2026-10-24 00:00:00-05', '2026-11-02 23:59:59-05'), -- 4
('Festival de Otoño Stanke', 25.00, '2026-11-01 00:00:00-05', '2026-11-30 23:59:59-05'), -- 5
('Black Friday Gaming',      50.00, '2026-11-27 00:00:00-05', '2026-11-30 23:59:59-05'); -- 6

INSERT INTO promocion_videojuego (promocion_id, videojuego_id) VALUES
(1, 1), (1, 2), (1, 5),
(2, 3), (2, 6), (2, 7),
(3, 1), (3, 2), (3, 4),
(4, 5),
(5, 3), (5, 8), (5, 9),
(6, 1), (6, 4);

-- ---------------------------------------------------------------------
-- 8. HISTORIAL_PRECIO (6): cambios de precio anteriores a las compras
-- ---------------------------------------------------------------------
INSERT INTO historial_precio (videojuego_id, precio_anterior, precio_nuevo, fecha_cambio) VALUES
(3, 19.99, 14.99, '2025-09-10 09:00:00-05'),
(1, 49.99, 39.99, '2025-11-01 08:00:00-05'),
(2, 24.99, 19.99, '2025-11-15 08:00:00-05'),
(4, 59.99, 49.99, '2025-11-20 08:00:00-05'),
(5, 29.99, 24.99, '2025-11-25 08:00:00-05'),
(7, 14.99, 12.99, '2026-02-01 08:00:00-05');

-- ---------------------------------------------------------------------
-- 9. COMPRA (30): tabla de mayor movimiento
--    Montos con descuento: Navidad 30 %, Clásicos 35 %, Verano 20 %,
--    Halloween 40 %, Otoño 25 % (ver promociones).
-- ---------------------------------------------------------------------
INSERT INTO compra (usuario_id, videojuego_id, fecha, monto, estado) VALUES
( 7,  1, '2025-12-02 19:15:00-05', 39.99, 'completada'),  --  1
( 7, 11, '2025-12-05 20:00:00-05',  0.00, 'completada'),  --  2 juego gratuito, hoy retirado
( 8,  3, '2025-12-10 10:30:00-05', 14.99, 'completada'),  --  3
( 9,  4, '2025-12-14 21:40:00-05', 49.99, 'completada'),  --  4
(10,  2, '2025-12-22 16:05:00-05', 13.99, 'completada'),  --  5 Navidad
(11,  5, '2025-12-28 23:10:00-05', 17.49, 'completada'),  --  6 Navidad
( 7,  2, '2026-01-03 18:45:00-05', 13.99, 'completada'),  --  7 Navidad
(12,  1, '2026-01-12 09:20:00-05', 39.99, 'completada'),  --  8
( 8,  5, '2026-01-25 22:00:00-05', 24.99, 'reembolsada'), --  9
(13,  4, '2026-02-02 17:35:00-05', 49.99, 'completada'),  -- 10
( 9,  6, '2026-02-20 20:10:00-05',  9.99, 'completada'),  -- 11
(10,  6, '2026-03-14 15:00:00-05',  6.49, 'completada'),  -- 12 Clásicos
(11,  3, '2026-03-15 11:25:00-05',  9.74, 'completada'),  -- 13 Clásicos
(12,  7, '2026-03-15 19:50:00-05',  8.44, 'completada'),  -- 14 Clásicos
(14,  1, '2026-03-20 21:30:00-05', 39.99, 'completada'),  -- 15
( 7,  4, '2026-04-08 18:00:00-05', 49.99, 'completada'),  -- 16
(13,  8, '2026-04-25 20:45:00-05', 29.99, 'completada'),  -- 17
( 8,  1, '2026-05-10 14:15:00-05', 39.99, 'completada'),  -- 18
(11,  1, '2026-06-21 10:00:00-05', 31.99, 'completada'),  -- 19 Verano
( 9,  2, '2026-06-25 19:30:00-05', 15.99, 'completada'),  -- 20 Verano
(12,  4, '2026-07-02 22:05:00-05', 39.99, 'reembolsada'), -- 21 Verano
(15,  6, '2026-07-15 16:40:00-05',  9.99, 'completada'),  -- 22
(10,  7, '2026-08-03 13:10:00-05', 12.99, 'completada'),  -- 23
(15,  1, '2026-08-19 21:00:00-05', 39.99, 'completada'),  -- 24
( 7,  5, '2026-09-05 20:20:00-05', 24.99, 'completada'),  -- 25
( 8,  8, '2026-09-18 17:55:00-05', 29.99, 'completada'),  -- 26
(11,  7, '2026-10-12 12:00:00-05', 12.99, 'completada'),  -- 27
(13,  5, '2026-10-25 22:30:00-05', 14.99, 'completada'),  -- 28 Halloween
(10,  5, '2026-10-30 23:45:00-05', 14.99, 'completada'),  -- 29 Halloween
( 9,  3, '2026-11-01 18:00:00-05', 11.24, 'completada');  -- 30 Otoño

-- ---------------------------------------------------------------------
-- 10. BIBLIOTECA (28): una fila por cada compra completada (RN-14)
-- ---------------------------------------------------------------------
INSERT INTO biblioteca (usuario_id, videojuego_id, fecha_adquisicion)
SELECT usuario_id, videojuego_id, fecha
  FROM compra
 WHERE estado = 'completada';

-- ---------------------------------------------------------------------
-- 11. LISTA_DESEOS (11): solo juegos que el jugador aún no posee
-- ---------------------------------------------------------------------
INSERT INTO lista_deseos (usuario_id, videojuego_id, fecha_agregado) VALUES
( 7, 8, '2026-05-02 20:10:00-05'),
( 7, 9, '2026-09-01 19:00:00-05'),
( 8, 5, '2026-02-10 21:30:00-05'),
( 8, 9, '2026-09-02 18:45:00-05'),
( 9, 8, '2026-05-15 12:20:00-05'),
(10, 1, '2026-06-01 17:05:00-05'),
(11, 9, '2026-08-30 22:40:00-05'),
(12, 4, '2026-07-20 10:15:00-05'),
(13, 3, '2026-10-28 23:00:00-05'),
(14, 4, '2026-03-25 16:30:00-05'),
(15, 3, '2026-10-02 14:55:00-05');

-- ---------------------------------------------------------------------
-- 12. RESENA (20): solo sobre juegos de la biblioteca (RN-15),
--     una por jugador y juego (RN-09)
-- ---------------------------------------------------------------------
INSERT INTO resena (usuario_id, videojuego_id, calificacion, comentario, fecha) VALUES
( 7,  1, 5, 'Una obra maestra: el mundo abierto esconde secretos en cada rincón.',                    '2025-12-09 22:00:00-05'),
( 7, 11, 2, 'Divertido con amigos, pero las partidas clasificatorias son muy tóxicas.',             '2025-12-07 21:15:00-05'),
( 8,  3, 4, 'Sobrevivir al primer invierno con amigos es un caos hermoso. Muy buen indie.',         '2025-12-18 10:20:00-05'),
(10,  2, 4, 'Los puzles con portales son geniales; el modo cooperativo es lo mejor.',               '2026-01-02 19:40:00-05'),
( 9,  4, 3, 'Gran escala, pero el inicio es lento y la curva de aprendizaje es dura.',              '2026-01-05 23:10:00-05'),
(11,  5, 5, 'El diseño de sonido da miedo de verdad. Jugarlo con audífonos es otra experiencia.',  '2026-01-08 00:30:00-05'),
( 7,  2, 4, 'Muy entretenido, y los diálogos de la IA son buenísimos.',                             '2026-01-10 18:00:00-05'),
(12,  1, 5, 'De lo mejor que he jugado; los jefes son difíciles pero justos.',                      '2026-01-25 20:30:00-05'),
(13,  4, 5, 'Las batallas de flotas en multijugador son espectaculares.',                           '2026-02-15 21:00:00-05'),
( 9,  6, 5, 'Difícil pero muy gratificante. Muy recomendado.',                                      '2026-03-01 14:00:00-05'),
(10,  6, 4, 'Buen nivel de reto, aunque algunas zonas se sienten repetidas.',                       '2026-03-20 16:45:00-05'),
(11,  3, 3, 'Entretenido, pero solo es difícil de verdad las primeras horas.',                     '2026-03-22 23:00:00-05'),
(12,  7, 4, 'Adictivo: gestionar el oxígeno de la colonia es un rompecabezas enorme.',              '2026-03-28 11:10:00-05'),
(14,  1, 2, 'El juego es bueno pero en mi equipo se cierra cada media hora.',                      '2026-03-28 22:35:00-05'),
( 7,  4, 4, 'Mucho contenido; una partida puede durar toda una tarde.',                             '2026-04-20 17:25:00-05'),
(13,  8, 3, 'Un clásico, aunque los gráficos ya se sienten viejos.',                                '2026-05-03 20:00:00-05'),
( 8,  1, 5, 'Valió cada peso. La banda sonora es increíble.',                                       '2026-05-20 13:50:00-05'),
(15,  6, 5, 'Pocas veces un juego engancha tanto con cada jefe.',                                   '2026-07-25 18:05:00-05'),
(10,  7, 5, 'Mi juego favorito para desconectarme después de clase.',                               '2026-08-15 21:20:00-05'),
( 7,  5, 4, 'Atmósfera impecable; el Tyrant persiguiéndote da miedo de verdad.',                    '2026-09-12 23:55:00-05');

-- ---------------------------------------------------------------------
-- 13. AMISTAD (7)
-- ---------------------------------------------------------------------
INSERT INTO amistad (usuario_solicita_id, usuario_recibe_id, estado, fecha) VALUES
( 7,  8, 'aceptada',  '2025-05-01 18:00:00-05'),
( 8,  9, 'aceptada',  '2025-06-10 20:30:00-05'),
( 9, 10, 'pendiente', '2025-07-03 12:15:00-05'),
(10,  7, 'aceptada',  '2025-07-20 19:45:00-05'),
(11, 12, 'rechazada', '2025-11-02 21:10:00-05'),
(13,  7, 'pendiente', '2026-02-01 16:00:00-05'),
(12, 15, 'aceptada',  '2026-06-20 22:30:00-05');
