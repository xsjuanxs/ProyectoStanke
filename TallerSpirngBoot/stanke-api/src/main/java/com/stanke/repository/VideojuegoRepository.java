package com.stanke.repository;

import com.stanke.model.Videojuego;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** CRUD de la tabla "videojuego" con JdbcTemplate. */
@Repository
public class VideojuegoRepository {

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    public VideojuegoRepository(JdbcTemplate jdbc, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = namedJdbc;
    }

    private static final String COLUMNAS =
            "id, titulo, descripcion, precio, fecha_lanzamiento, estado";

    // El RowMapper lee nombres de COLUMNA (fecha_lanzamiento);
    // el JSON usa nombres de ATRIBUTO (fechaLanzamiento)
    private static final RowMapper<Videojuego> MAPPER = (rs, rowNum) -> {
        Videojuego v = new Videojuego();
        v.setId(rs.getLong("id"));
        v.setTitulo(rs.getString("titulo"));
        v.setDescripcion(rs.getString("descripcion"));
        v.setPrecio(rs.getBigDecimal("precio"));
        v.setFechaLanzamiento(rs.getObject("fecha_lanzamiento", LocalDate.class)); // admite NULL
        v.setEstado(rs.getString("estado"));
        return v;
    };

    // ── READ ───────────────────────────────────────────────────────────

    public List<Videojuego> findAll() {
        return jdbc.query("SELECT " + COLUMNAS + " FROM videojuego ORDER BY id", MAPPER);
    }

    public Optional<Videojuego> findById(long id) {
        return jdbc.query("SELECT " + COLUMNAS + " FROM videojuego WHERE id = ?", MAPPER, id)
                   .stream()
                   .findFirst();
    }

    // ── CREATE ─────────────────────────────────────────────────────────

    public Videojuego save(Videojuego v) {
        String sql = """
                INSERT INTO videojuego (titulo, descripcion, precio, fecha_lanzamiento, estado)
                VALUES (:titulo, :descripcion, :precio, :fechaLanzamiento, :estado)
                """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        // "id" = nombre EXACTO de la llave primaria de videojuego
        namedJdbc.update(sql, parametros(v), keyHolder, new String[]{"id"});
        v.setId(keyHolder.getKey().longValue());
        return v;
    }

    // ── UPDATE ─────────────────────────────────────────────────────────

    public boolean update(long id, Videojuego v) {
        String sql = """
                UPDATE videojuego
                   SET titulo = :titulo, descripcion = :descripcion, precio = :precio,
                       fecha_lanzamiento = :fechaLanzamiento, estado = :estado
                 WHERE id = :id
                """;
        return namedJdbc.update(sql, parametros(v).addValue("id", id)) > 0;
    }

    // ── DELETE ─────────────────────────────────────────────────────────

    public boolean delete(long id) {
        return jdbc.update("DELETE FROM videojuego WHERE id = ?", id) > 0;
    }

    private static MapSqlParameterSource parametros(Videojuego v) {
        return new MapSqlParameterSource()
                .addValue("titulo",           v.getTitulo())
                .addValue("descripcion",      v.getDescripcion())
                .addValue("precio",           v.getPrecio())
                .addValue("fechaLanzamiento", v.getFechaLanzamiento())
                .addValue("estado",           v.getEstado());
    }
}
