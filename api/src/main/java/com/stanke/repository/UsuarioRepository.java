package com.stanke.repository;

import com.stanke.model.Usuario;
import com.stanke.model.UsuarioRequest;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Consultas de "usuario", recargas y consultas del jugador (vistas y subconsultas). */
@Repository
public class UsuarioRepository {

    private static final String COLUMNAS =
            "id, nombre, correo, rol, estado, fecha_registro, saldo";

    // DataClassRowMapper llena el record por nombre: fecha_registro → fechaRegistro
    private static final RowMapper<Usuario> MAPPER = new DataClassRowMapper<>(Usuario.class);

    private final JdbcTemplate jdbc;
    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(12);

    public UsuarioRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ── CRUD ───────────────────────────────────────────────────────────

    /** Todos los usuarios, o solo los de un rol si se indica. */
    public List<Usuario> findAll(String rol) {
        if (rol == null || rol.isBlank()) {
            return jdbc.query("SELECT " + COLUMNAS + " FROM usuario ORDER BY id", MAPPER);
        }
        return jdbc.query("SELECT " + COLUMNAS + " FROM usuario WHERE rol = ? ORDER BY id", MAPPER, rol);
    }

    public Optional<Usuario> findById(long id) {
        return jdbc.query("SELECT " + COLUMNAS + " FROM usuario WHERE id = ?", MAPPER, id)
                   .stream().findFirst();
    }

    /**
     * INSERT ... RETURNING devuelve la fila completa con los DEFAULT
     * (estado, fecha_registro, saldo). Correo repetido → UNIQUE → 409.
     */
    public Usuario save(UsuarioRequest u) {
        if (u.contrasena() == null || u.contrasena().isBlank()) {
            throw new IllegalArgumentException("La contraseña es obligatoria");
        }
        return jdbc.queryForObject("""
                INSERT INTO usuario (nombre, correo, contrasena_hash, rol, estado)
                VALUES (?, ?, ?, ?, coalesce(?, 'activo'))
                RETURNING """ + " " + COLUMNAS,
                MAPPER, u.nombre(), u.correo(), bcrypt.encode(u.contrasena()), u.rol(), u.estado());
    }

    /** Actualiza datos de la cuenta; la contraseña solo si viene. false si el id no existe. */
    public boolean update(long id, UsuarioRequest u) {
        String hash = (u.contrasena() == null || u.contrasena().isBlank())
                ? null : bcrypt.encode(u.contrasena());
        return jdbc.update("""
                UPDATE usuario
                   SET nombre = ?, correo = ?, rol = ?, estado = ?,
                       contrasena_hash = coalesce(?, contrasena_hash)
                 WHERE id = ?
                """, u.nombre(), u.correo(), u.rol(), u.estado(), hash, id) > 0;
    }

    /** Si el usuario tiene compras o reseñas, la FK (ON DELETE RESTRICT) lo impide → 409. */
    public boolean delete(long id) {
        return jdbc.update("DELETE FROM usuario WHERE id = ?", id) > 0;
    }

    // ── Inicio de sesión ───────────────────────────────────────────────

    /**
     * Busca el usuario por correo y compara la contraseña con su hash BCrypt.
     * Vacío si el correo no existe o la contraseña no coincide.
     * El hash nunca sale de este método.
     */
    public Optional<Usuario> autenticar(String correo, String contrasena) {
        List<Map<String, Object>> filas = jdbc.queryForList(
                "SELECT id, contrasena_hash FROM usuario WHERE lower(correo) = lower(?)", correo);
        if (filas.isEmpty()) {
            return Optional.empty();
        }
        String hash = (String) filas.get(0).get("contrasena_hash");
        if (!bcrypt.matches(contrasena, hash)) {
            return Optional.empty();
        }
        return findById(((Number) filas.get(0).get("id")).longValue());
    }

    /** Id del perfil de desarrollador (tabla desarrollador, 1:1 con usuario). */
    public Optional<Long> desarrolladorDe(long usuarioId) {
        return jdbc.queryForList("SELECT id FROM desarrollador WHERE usuario_id = ?", Long.class, usuarioId)
                   .stream().findFirst();
    }

    // ── Procedimiento: recarga de saldo ───────────────────────────────

    /** CALL pr_recargar_saldo: devuelve el saldo nuevo en el parámetro INOUT. */
    public BigDecimal recargar(long id, BigDecimal monto) {
        return jdbc.queryForObject("CALL pr_recargar_saldo(?, ?, NULL)", BigDecimal.class, id, monto);
    }

    // ── Vistas y subconsultas ──────────────────────────────────────────

    /** VISTA v_compras_detalle: compras del jugador con el título del juego. */
    public List<Map<String, Object>> compras(long id) {
        return Filas.camel(jdbc.queryForList(
                "SELECT * FROM v_compras_detalle WHERE usuario_id = ? ORDER BY fecha DESC", id));
    }

    /** VISTA v_biblioteca_jugador: juegos que posee. */
    public List<Map<String, Object>> biblioteca(long id) {
        return Filas.camel(jdbc.queryForList(
                "SELECT * FROM v_biblioteca_jugador WHERE usuario_id = ? ORDER BY titulo", id));
    }

    /** SUBCONSULTA fn_recomendaciones (IN + NOT EXISTS). */
    public List<Map<String, Object>> recomendaciones(long id) {
        return Filas.camel(jdbc.queryForList("SELECT * FROM fn_recomendaciones(?)", id));
    }

    /** SUBCONSULTA fn_jugadores_sobre_promedio (subconsulta en FROM y en WHERE). */
    public List<Map<String, Object>> topCompradores() {
        return Filas.camel(jdbc.queryForList("SELECT * FROM fn_jugadores_sobre_promedio()"));
    }

    // ── Lista de deseos ────────────────────────────────────────────────

    /** Lista de deseos con el precio vigente que muestra v_catalogo. */
    public List<Map<String, Object>> deseos(long id) {
        return Filas.camel(jdbc.queryForList("""
                SELECT c.id, c.titulo, c.precio, c.descuento, c.precio_vigente, ld.fecha_agregado
                  FROM lista_deseos ld
                  JOIN v_catalogo c ON c.id = ld.videojuego_id
                 WHERE ld.usuario_id = ?
                 ORDER BY ld.fecha_agregado DESC
                """, id));
    }

    /** PK (usuario, videojuego) repetida → 409; FK a un id inexistente → 409. */
    public void agregarDeseo(long id, long videojuegoId) {
        jdbc.update("INSERT INTO lista_deseos (usuario_id, videojuego_id) VALUES (?, ?)", id, videojuegoId);
    }

    public boolean quitarDeseo(long id, long videojuegoId) {
        return jdbc.update("DELETE FROM lista_deseos WHERE usuario_id = ? AND videojuego_id = ?",
                id, videojuegoId) > 0;
    }
}
