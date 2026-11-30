package com.stanke.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Consultas del catálogo. Las vistas y la función de búsqueda están en
 * sql/04_vistas_subconsultas.sql, donde se explica cada JOIN y subconsulta.
 */
@Repository
public class CatalogoRepository {

    private final JdbcTemplate jdbc;

    public CatalogoRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** VISTA v_catalogo (JOIN desarrollador, géneros, precio vigente, calificación, ventas). */
    public List<Map<String, Object>> catalogo(boolean todos) {
        String sql = todos
                ? "SELECT * FROM v_catalogo ORDER BY id"
                : "SELECT * FROM v_catalogo WHERE estado = 'publicado' ORDER BY titulo";
        return Filas.camel(jdbc.queryForList(sql));
    }

    /**
     * SUBCONSULTA fn_buscar_videojuegos: el filtro por género es un
     * EXISTS (SELECT 1 FROM videojuego_genero WHERE ...) correlacionado.
     * Un parámetro NULL significa "sin ese filtro".
     */
    public List<Map<String, Object>> buscar(String texto, Long generoId, BigDecimal precioMax) {
        String t = (texto == null || texto.isBlank()) ? null : texto.trim();
        return Filas.camel(jdbc.queryForList(
                "SELECT * FROM fn_buscar_videojuegos(?::text, ?::bigint, ?::numeric)",
                t, generoId, precioMax));
    }

    /** VISTA v_top_vendidos (JOIN compra + videojuego + desarrollador, RANK()). */
    public List<Map<String, Object>> topVendidos(int limite) {
        return Filas.camel(jdbc.queryForList(
                "SELECT * FROM v_top_vendidos ORDER BY posicion, titulo LIMIT ?", limite));
    }
}
