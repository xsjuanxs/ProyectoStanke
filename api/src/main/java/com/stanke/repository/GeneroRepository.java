package com.stanke.repository;

import com.stanke.model.Genero;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** CRUD de "genero". */
@Repository
public class GeneroRepository {

    private static final RowMapper<Genero> MAPPER = new DataClassRowMapper<>(Genero.class);

    private final JdbcTemplate jdbc;

    public GeneroRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Genero> findAll() {
        return jdbc.query("SELECT id, nombre, descripcion FROM genero ORDER BY nombre", MAPPER);
    }

    public Optional<Genero> findById(long id) {
        return jdbc.query("SELECT id, nombre, descripcion FROM genero WHERE id = ?", MAPPER, id)
                   .stream().findFirst();
    }

    /** Nombre repetido (uq_genero_nombre) → 409. */
    public Genero save(Genero g) {
        return jdbc.queryForObject(
                "INSERT INTO genero (nombre, descripcion) VALUES (?, ?) RETURNING id, nombre, descripcion",
                MAPPER, g.nombre(), g.descripcion());
    }

    public boolean update(long id, Genero g) {
        return jdbc.update("UPDATE genero SET nombre = ?, descripcion = ? WHERE id = ?",
                g.nombre(), g.descripcion(), id) > 0;
    }

    /** Si algún juego lo usa, la FK de videojuego_genero (ON DELETE RESTRICT) lo impide → 409. */
    public boolean delete(long id) {
        return jdbc.update("DELETE FROM genero WHERE id = ?", id) > 0;
    }
}
