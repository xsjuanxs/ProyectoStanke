package com.stanke.repository;

import com.stanke.model.Desarrollador;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** CRUD de "desarrollador" y reporte de ventas (RF-15). */
@Repository
public class DesarrolladorRepository {

    private static final String COLUMNAS = "id, usuario_id, nombre, pais, sitio_web";
    private static final RowMapper<Desarrollador> MAPPER = new DataClassRowMapper<>(Desarrollador.class);

    private final JdbcTemplate jdbc;

    public DesarrolladorRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Desarrollador> findAll() {
        return jdbc.query("SELECT " + COLUMNAS + " FROM desarrollador ORDER BY id", MAPPER);
    }

    public Optional<Desarrollador> findById(long id) {
        return jdbc.query("SELECT " + COLUMNAS + " FROM desarrollador WHERE id = ?", MAPPER, id)
                   .stream().findFirst();
    }

    /** usuario_id repetido (UNIQUE) o inexistente (FK) → 409. */
    public Desarrollador save(Desarrollador d) {
        return jdbc.queryForObject("""
                INSERT INTO desarrollador (usuario_id, nombre, pais, sitio_web)
                VALUES (?, ?, ?, ?)
                RETURNING""" + " " + COLUMNAS,
                MAPPER, d.usuarioId(), d.nombre(), d.pais(), d.sitioWeb());
    }

    public boolean update(long id, Desarrollador d) {
        return jdbc.update("""
                UPDATE desarrollador
                   SET usuario_id = ?, nombre = ?, pais = ?, sitio_web = ?
                 WHERE id = ?
                """, d.usuarioId(), d.nombre(), d.pais(), d.sitioWeb(), id) > 0;
    }

    /** Si tiene videojuegos, la FK de videojuego (ON DELETE RESTRICT) lo impide → 409. */
    public boolean delete(long id) {
        return jdbc.update("DELETE FROM desarrollador WHERE id = ?", id) > 0;
    }

    /** RF-15 · función fn_reporte_ventas_desarrollador (sus RAISE EXCEPTION → 400). */
    public List<Map<String, Object>> reporteVentas(long id, LocalDate desde, LocalDate hasta) {
        return Filas.camel(jdbc.queryForList(
                "SELECT * FROM fn_reporte_ventas_desarrollador(?, ?, ?)", id, desde, hasta));
    }
}
