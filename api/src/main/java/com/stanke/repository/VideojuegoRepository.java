package com.stanke.repository;

import com.stanke.model.NuevoVideojuego;
import com.stanke.model.Videojuego;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** CRUD de "videojuego": el alta usa el procedimiento pr_publicar_videojuego (RF-03). */
@Repository
public class VideojuegoRepository {

    private static final String COLUMNAS =
            "id, desarrollador_id, titulo, descripcion, precio, fecha_lanzamiento, estado";
    private static final RowMapper<Videojuego> MAPPER = new DataClassRowMapper<>(Videojuego.class);

    private final JdbcTemplate jdbc;

    public VideojuegoRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Videojuego> findAll() {
        return jdbc.query("SELECT " + COLUMNAS + " FROM videojuego ORDER BY id", MAPPER);
    }

    public Optional<Videojuego> findById(long id) {
        return jdbc.query("SELECT " + COLUMNAS + " FROM videojuego WHERE id = ?", MAPPER, id)
                   .stream().findFirst();
    }

    /**
     * CALL pr_publicar_videojuego(...). Los arreglos de Java se envían como
     * BIGINT[] y TEXT[] con SqlArrayValue. El procedimiento devuelve el id
     * nuevo en su parámetro INOUT; sus RAISE EXCEPTION llegan como 400.
     * Con autocommit, el CALL es una transacción: si falla un género o una
     * imagen, tampoco queda el videojuego.
     */
    public long publicar(NuevoVideojuego v) {
        Object generos  = v.generoIds() == null ? null : new SqlArrayValue("bigint", v.generoIds().toArray());
        Object imagenes = v.imagenes()  == null ? null : new SqlArrayValue("text",   v.imagenes().toArray());
        return jdbc.queryForObject(
                "CALL pr_publicar_videojuego(?, ?, ?, ?, ?::date, ?::bigint[], ?::text[], NULL)",
                Long.class,
                v.desarrolladorId(), v.titulo(), v.descripcion(), v.precio(),
                v.fechaLanzamiento(), generos, imagenes);
    }

    /**
     * Si cambia el precio, trg_rn16_historial_precio (AFTER UPDATE) inserta
     * la fila de auditoría en historial_precio. Precio negativo → CHECK → 409.
     */
    public boolean update(long id, Videojuego v) {
        return jdbc.update("""
                UPDATE videojuego
                   SET desarrollador_id = ?, titulo = ?, descripcion = ?, precio = ?,
                       fecha_lanzamiento = ?, estado = ?
                 WHERE id = ?
                """, v.desarrolladorId(), v.titulo(), v.descripcion(), v.precio(),
                v.fechaLanzamiento(), v.estado(), id) > 0;
    }

    /**
     * Si el juego tiene compras, reseñas o historial de precio, sus FK
     * (ON DELETE RESTRICT) lo impiden → 409. Géneros, imágenes, biblioteca y
     * lista de deseos se borran en cascada.
     */
    public boolean delete(long id) {
        return jdbc.update("DELETE FROM videojuego WHERE id = ?", id) > 0;
    }

    /** Géneros e imágenes del juego (para el detalle). */
    public Map<String, Object> extras(long id) {
        List<Map<String, Object>> generos = jdbc.queryForList("""
                SELECT g.id, g.nombre FROM videojuego_genero vg
                  JOIN genero g ON g.id = vg.genero_id
                 WHERE vg.videojuego_id = ? ORDER BY g.nombre
                """, id);
        List<String> imagenes = jdbc.queryForList(
                "SELECT url FROM imagen_videojuego WHERE videojuego_id = ? ORDER BY orden", String.class, id);
        return Map.of("generos", generos, "imagenes", imagenes);
    }

    /** Auditoría que llena el trigger RN-16 (más reciente primero). */
    public List<Map<String, Object>> historialPrecios(long id) {
        return Filas.camel(jdbc.queryForList("""
                SELECT id, precio_anterior, precio_nuevo, fecha_cambio
                  FROM historial_precio
                 WHERE videojuego_id = ?
                 ORDER BY fecha_cambio DESC, id DESC
                """, id));
    }
}
