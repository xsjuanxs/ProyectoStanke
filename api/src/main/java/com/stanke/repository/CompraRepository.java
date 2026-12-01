package com.stanke.repository;

import com.stanke.model.CompraRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Compras: el caso de uso principal (pr_comprar_videojuegos) y el reembolso
 * (pr_reembolsar_compra). Las lecturas usan la vista v_compras_detalle.
 */
@Repository
public class CompraRepository {

    private final JdbcTemplate jdbc;

    public CompraRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> findAll() {
        return Filas.camel(jdbc.queryForList("SELECT * FROM v_compras_detalle ORDER BY id DESC"));
    }

    public Optional<Map<String, Object>> findById(long id) {
        return jdbc.queryForList("SELECT * FROM v_compras_detalle WHERE id = ?", id)
                   .stream().findFirst().map(Filas::camel);
    }

    /**
     * CASO DE USO PRINCIPAL (R8) · una sola transacción.
     *
     * Se eligió CALL a un procedimiento (y no @Transactional en Java) porque:
     *  - JdbcTemplate trabaja en autocommit: PostgreSQL ejecuta el CALL completo
     *    como UNA transacción. Si cualquier juego del carrito falla, el
     *    RAISE EXCEPTION aborta y se deshace todo (compras, biblioteca, saldo).
     *  - Los bloqueos (SELECT ... FOR UPDATE del jugador) se toman y se liberan
     *    dentro de la base, en un solo viaje de red, sin dejar una transacción
     *    abierta en Java mientras se valida.
     *  - Las mismas reglas aplican si la compra se hace desde pgAdmin.
     *
     * Devuelve los id de las compras creadas (parámetro INOUT p_compras BIGINT[]).
     */
    public List<Long> comprar(CompraRequest r) {
        Object juegos = r.videojuegoIds() == null ? null
                : new SqlArrayValue("bigint", r.videojuegoIds().toArray());
        Long[] ids = jdbc.queryForObject(
                "CALL pr_comprar_videojuegos(?, ?::bigint[], NULL)",
                (rs, n) -> (Long[]) rs.getArray(1).getArray(),
                r.usuarioId(), juegos);
        return Arrays.asList(ids);
    }

    /** Saldo del jugador después de la compra (para la respuesta). */
    public Object saldo(long usuarioId) {
        return jdbc.queryForObject("SELECT saldo FROM usuario WHERE id = ?", Object.class, usuarioId);
    }

    /** CALL pr_reembolsar_compra (RF-17): sus validaciones responden 400. */
    public void reembolsar(long usuarioId, long compraId) {
        jdbc.update("CALL pr_reembolsar_compra(?, ?)", usuarioId, compraId);
    }
}
