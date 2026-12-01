package com.stanke.repository;

import com.stanke.model.Promocion;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

import java.sql.Array;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** Promociones: alta con pr_crear_promocion (RF-14), edición y borrado directos. */
@Repository
public class PromocionRepository {

    // array_agg reúne en un BIGINT[] los juegos de la promoción (LEFT JOIN: puede no tener)
    private static final String SELECT = """
            SELECT p.id, p.nombre, p.descuento, p.fecha_inicio, p.fecha_fin,
                   coalesce(array_agg(pv.videojuego_id ORDER BY pv.videojuego_id)
                            FILTER (WHERE pv.videojuego_id IS NOT NULL), '{}') AS videojuegos
              FROM promocion p
              LEFT JOIN promocion_videojuego pv ON pv.promocion_id = p.id
            """;

    private static final RowMapper<Promocion> MAPPER = (rs, n) -> {
        Array arr = rs.getArray("videojuegos");
        List<Long> juegos = Arrays.asList((Long[]) arr.getArray());
        return new Promocion(rs.getLong("id"), rs.getString("nombre"), rs.getBigDecimal("descuento"),
                rs.getObject("fecha_inicio", OffsetDateTime.class),
                rs.getObject("fecha_fin", OffsetDateTime.class), juegos);
    };

    private final JdbcTemplate jdbc;

    public PromocionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Promocion> findAll() {
        return jdbc.query(SELECT + " GROUP BY p.id ORDER BY p.fecha_inicio DESC", MAPPER);
    }

    public Optional<Promocion> findById(long id) {
        return jdbc.query(SELECT + " WHERE p.id = ? GROUP BY p.id", MAPPER, id).stream().findFirst();
    }

    /** CALL pr_crear_promocion: valida RN-10, fechas y juegos (RAISE → 400). Devuelve el id. */
    public long crear(Promocion p) {
        Object juegos = p.videojuegoIds() == null ? null
                : new SqlArrayValue("bigint", p.videojuegoIds().toArray());
        return jdbc.queryForObject("CALL pr_crear_promocion(?, ?, ?, ?, ?::bigint[], NULL)", Long.class,
                p.nombre(), p.descuento(), p.fechaInicio(), p.fechaFin(), juegos);
    }

    /** Cambia nombre, descuento y fechas; los CHECK de RN-10 responden 409. */
    public boolean update(long id, Promocion p) {
        return jdbc.update("""
                UPDATE promocion SET nombre = ?, descuento = ?, fecha_inicio = ?, fecha_fin = ?
                 WHERE id = ?
                """, p.nombre(), p.descuento(), p.fechaInicio(), p.fechaFin(), id) > 0;
    }

    /** promocion_videojuego se borra en cascada. */
    public boolean delete(long id) {
        return jdbc.update("DELETE FROM promocion WHERE id = ?", id) > 0;
    }
}
