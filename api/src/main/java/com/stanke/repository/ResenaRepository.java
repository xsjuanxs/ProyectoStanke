package com.stanke.repository;

import com.stanke.model.Resena;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** CRUD de "resena". El INSERT dispara el trigger BEFORE trg_rn15_resena_solo_propios. */
@Repository
public class ResenaRepository {

    private static final String COLUMNAS =
            "id, usuario_id, videojuego_id, calificacion, comentario, fecha";
    private static final RowMapper<Resena> MAPPER = new DataClassRowMapper<>(Resena.class);

    private final JdbcTemplate jdbc;

    public ResenaRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Filtros opcionales por juego y/o por autor. */
    public List<Resena> findAll(Long videojuegoId, Long usuarioId) {
        StringBuilder sql = new StringBuilder("SELECT " + COLUMNAS + " FROM resena WHERE true");
        List<Object> params = new ArrayList<>();
        if (videojuegoId != null) { sql.append(" AND videojuego_id = ?"); params.add(videojuegoId); }
        if (usuarioId != null)    { sql.append(" AND usuario_id = ?");    params.add(usuarioId); }
        sql.append(" ORDER BY fecha DESC, id DESC");
        return jdbc.query(sql.toString(), MAPPER, params.toArray());
    }

    public Optional<Resena> findById(long id) {
        return jdbc.query("SELECT " + COLUMNAS + " FROM resena WHERE id = ?", MAPPER, id)
                   .stream().findFirst();
    }

    /**
     * Si el juego no está en la biblioteca del autor, el trigger RN-15 lanza
     * check_violation (23514) → 409 con su mensaje.
     */
    public Resena save(Resena r) {
        return jdbc.queryForObject("""
                INSERT INTO resena (usuario_id, videojuego_id, calificacion, comentario)
                VALUES (?, ?, ?, ?)
                RETURNING""" + " " + COLUMNAS,
                MAPPER, r.usuarioId(), r.videojuegoId(), r.calificacion(), r.comentario());
    }

    /** Solo se edita la calificación y el comentario (el autor y el juego no cambian). */
    public boolean update(long id, Resena r) {
        return jdbc.update("UPDATE resena SET calificacion = ?, comentario = ?, fecha = now() WHERE id = ?",
                r.calificacion(), r.comentario(), id) > 0;
    }

    public boolean delete(long id) {
        return jdbc.update("DELETE FROM resena WHERE id = ?", id) > 0;
    }
}
