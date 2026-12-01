-- =====================================================================
-- Stanke · 05_indices.sql · Índices de apoyo (R7)
-- Se ejecuta después de 01 a 04 (puede ejecutarse varias veces).
--
-- PostgreSQL crea un índice automáticamente solo para las PRIMARY KEY
-- y los UNIQUE, NO para las llaves foráneas. Los índices de este script
-- cubren las columnas por las que la API filtra o une con más
-- frecuencia. Cada uno indica la consulta (endpoint) que lo usa.
--
-- Nota: las llaves primarias compuestas (videojuego_id, genero_id) o
-- (promocion_id, videojuego_id) solo sirven para buscar por su PRIMERA
-- columna; por eso hacen falta índices sobre la segunda.
-- =====================================================================

-- ---------------------------------------------------------------------
-- ix_compra_usuario
-- Por qué: "mis compras" (GET /usuarios/{id}/compras y la pestaña Comprar
-- de la interfaz) filtra compra por usuario_id en cada carga. compra es
-- la tabla que más crece (una fila por venta); sin el índice cada
-- consulta recorre toda la tabla.
-- ---------------------------------------------------------------------
CREATE INDEX IF NOT EXISTS ix_compra_usuario
    ON compra (usuario_id);

-- ---------------------------------------------------------------------
-- ix_compra_videojuego_fecha
-- Por qué: el reporte de ventas (fn_reporte_ventas_desarrollador, RF-15)
-- une compra por videojuego_id y filtra por un rango de fecha; la vista
-- v_top_vendidos agrupa por videojuego_id. El índice compuesto
-- (videojuego_id, fecha) resuelve las dos cosas con un solo recorrido.
-- ---------------------------------------------------------------------
CREATE INDEX IF NOT EXISTS ix_compra_videojuego_fecha
    ON compra (videojuego_id, fecha);

-- ---------------------------------------------------------------------
-- ix_videojuego_desarrollador
-- Por qué: el reporte de ventas filtra videojuego por desarrollador_id
-- y, al borrar un desarrollador, PostgreSQL busca sus juegos para
-- validar la FK (ON DELETE RESTRICT).
-- ---------------------------------------------------------------------
CREATE INDEX IF NOT EXISTS ix_videojuego_desarrollador
    ON videojuego (desarrollador_id);

-- ---------------------------------------------------------------------
-- ix_videojuego_genero_genero
-- Por qué: la búsqueda por género (fn_buscar_videojuegos, subconsulta
-- EXISTS ... WHERE genero_id = ?) y las recomendaciones
-- (fn_recomendaciones) buscan por genero_id, que es la SEGUNDA columna
-- de la llave primaria y por eso no puede usar su índice.
-- ---------------------------------------------------------------------
CREATE INDEX IF NOT EXISTS ix_videojuego_genero_genero
    ON videojuego_genero (genero_id);

-- ---------------------------------------------------------------------
-- ix_promocion_videojuego_vj
-- Por qué: cada fila del catálogo (v_catalogo) y cada compra
-- (pr_comprar_videojuego) calcula el descuento vigente de un juego
-- buscando promocion_videojuego por videojuego_id (segunda columna de
-- la PK).
-- ---------------------------------------------------------------------
CREATE INDEX IF NOT EXISTS ix_promocion_videojuego_vj
    ON promocion_videojuego (videojuego_id);

-- ---------------------------------------------------------------------
-- ix_resena_videojuego
-- Por qué: v_catalogo calcula la calificación promedio y el número de
-- reseñas de cada juego (subconsulta por videojuego_id) y
-- GET /resenas?videojuegoId= lista las reseñas de un juego.
-- ---------------------------------------------------------------------
CREATE INDEX IF NOT EXISTS ix_resena_videojuego
    ON resena (videojuego_id);

-- ---------------------------------------------------------------------
-- ix_historial_precio_vj
-- Por qué: GET /videojuegos/{id}/historial-precios consulta la auditoría
-- de un juego; historial_precio solo crece (la llena un trigger).
-- ---------------------------------------------------------------------
CREATE INDEX IF NOT EXISTS ix_historial_precio_vj
    ON historial_precio (videojuego_id, fecha_cambio);
