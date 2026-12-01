package com.stanke.repository;

import com.stanke.model.Compra;
import com.stanke.model.CompraRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/** Consultas de la tabla "compra" y llamada al procedimiento pr_comprar_videojuego. */
@Repository
public class CompraRepository {

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    public CompraRepository(JdbcTemplate jdbc, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = namedJdbc;
    }

    private static final String COLUMNAS =
            "id, usuario_id, videojuego_id, fecha, monto, estado";

    private static final RowMapper<Compra> MAPPER = (rs, rowNum) -> {
        Compra c = new Compra();
        c.setId(rs.getLong("id"));
        c.setUsuarioId(rs.getLong("usuario_id"));
        c.setVideojuegoId(rs.getLong("videojuego_id"));
        c.setFecha(rs.getObject("fecha", OffsetDateTime.class));
        c.setMonto(rs.getBigDecimal("monto"));
        c.setEstado(rs.getString("estado"));
        return c;
    };

    public List<Compra> findAll() {
        return jdbc.query("SELECT " + COLUMNAS + " FROM compra ORDER BY id", MAPPER);
    }

    public Optional<Compra> findById(long id) {
        return jdbc.query("SELECT " + COLUMNAS + " FROM compra WHERE id = ?", MAPPER, id)
                   .stream()
                   .findFirst();
    }

    /**
     * INSERT directo (sin validaciones en Java): si usuarioId o videojuegoId
     * no existen, PostgreSQL rechaza la fila por la FK → 409.
     * La fecha la pone el DEFAULT de la tabla; por eso se vuelve a leer la fila.
     */
    public Compra save(Compra c) {
        String sql = """
                INSERT INTO compra (usuario_id, videojuego_id, monto, estado)
                VALUES (:usuarioId, :videojuegoId, :monto, :estado)
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("usuarioId",    c.getUsuarioId())
                .addValue("videojuegoId", c.getVideojuegoId())
                .addValue("monto",        c.getMonto())
                .addValue("estado",       c.getEstado());

        KeyHolder keyHolder = new GeneratedKeyHolder();
        namedJdbc.update(sql, params, keyHolder, new String[]{"id"});
        return findById(keyHolder.getKey().longValue()).orElseThrow();
    }

    /**
     * Caso de uso completo: CALL al procedimiento, que valida las reglas con
     * RAISE EXCEPTION (→ 400) y devuelve el id de la compra en su parámetro INOUT.
     */
    public Compra comprar(CompraRequest r) {
        Long id = jdbc.queryForObject("CALL pr_comprar_videojuego(?, ?, NULL)",
                                      Long.class, r.usuarioId(), r.videojuegoId());
        return findById(id).orElseThrow();
    }
}
