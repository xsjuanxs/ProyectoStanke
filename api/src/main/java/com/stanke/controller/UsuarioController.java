package com.stanke.controller;

import com.stanke.error.NoEncontradoException;
import com.stanke.model.Usuario;
import com.stanke.model.UsuarioRequest;
import com.stanke.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Usuarios (CRUD) y operaciones del jugador.
 *
 *   GET    /usuarios[?rol=jugador]            lista                         200
 *   GET    /usuarios/{id}                     uno                           200 · 404
 *   POST   /usuarios                          crea                          201 · 400 · 409
 *   PUT    /usuarios/{id}                     actualiza                     200 · 404 · 409
 *   DELETE /usuarios/{id}                     elimina                       204 · 404 · 409
 *   POST   /usuarios/{id}/recargas {monto}    CALL pr_recargar_saldo        200 · 400
 *   GET    /usuarios/{id}/compras             vista v_compras_detalle       200 · 404
 *   GET    /usuarios/{id}/biblioteca          vista v_biblioteca_jugador    200 · 404
 *   GET    /usuarios/{id}/recomendaciones     subconsulta fn_recomendaciones 200 · 404
 *   GET    /usuarios/top-compradores          subconsulta (FROM + WHERE)    200
 *   GET    /usuarios/{id}/deseos              lista de deseos               200 · 404
 *   POST   /usuarios/{id}/deseos/{juegoId}    agrega a la lista             201 · 409
 *   DELETE /usuarios/{id}/deseos/{juegoId}    quita de la lista             204 · 404
 */
@RestController
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioRepository repo;

    public UsuarioController(UsuarioRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Usuario> listar(@RequestParam(name = "rol", required = false) String rol) {
        return repo.findAll(rol);
    }

    @GetMapping("/{id}")
    public Usuario buscar(@PathVariable("id") long id) {
        return existente(id);
    }

    @PostMapping
    public ResponseEntity<Usuario> crear(@RequestBody UsuarioRequest usuario) {
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.save(usuario));
    }

    @PutMapping("/{id}")
    public Usuario actualizar(@PathVariable("id") long id, @RequestBody UsuarioRequest usuario) {
        if (!repo.update(id, usuario)) {
            throw NoEncontradoException.de("El usuario", id);
        }
        return existente(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") long id) {
        if (!repo.delete(id)) {
            throw NoEncontradoException.de("El usuario", id);
        }
        return ResponseEntity.noContent().build();
    }

    /** Cuerpo: {"monto": 50}. Responde {"usuarioId": 9, "saldo": 170.00}. */
    @PostMapping("/{id}/recargas")
    public Map<String, Object> recargar(@PathVariable("id") long id,
                                        @RequestBody Map<String, BigDecimal> cuerpo) {
        BigDecimal saldo = repo.recargar(id, cuerpo.get("monto"));
        return Map.of("usuarioId", id, "saldo", saldo);
    }

    @GetMapping("/{id}/compras")
    public List<Map<String, Object>> compras(@PathVariable("id") long id) {
        existente(id);
        return repo.compras(id);
    }

    @GetMapping("/{id}/biblioteca")
    public List<Map<String, Object>> biblioteca(@PathVariable("id") long id) {
        existente(id);
        return repo.biblioteca(id);
    }

    @GetMapping("/{id}/recomendaciones")
    public List<Map<String, Object>> recomendaciones(@PathVariable("id") long id) {
        existente(id);
        return repo.recomendaciones(id);
    }

    @GetMapping("/top-compradores")
    public List<Map<String, Object>> topCompradores() {
        return repo.topCompradores();
    }

    @GetMapping("/{id}/deseos")
    public List<Map<String, Object>> deseos(@PathVariable("id") long id) {
        existente(id);
        return repo.deseos(id);
    }

    @PostMapping("/{id}/deseos/{videojuegoId}")
    public ResponseEntity<Void> agregarDeseo(@PathVariable("id") long id,
                                             @PathVariable("videojuegoId") long videojuegoId) {
        repo.agregarDeseo(id, videojuegoId);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @DeleteMapping("/{id}/deseos/{videojuegoId}")
    public ResponseEntity<Void> quitarDeseo(@PathVariable("id") long id,
                                            @PathVariable("videojuegoId") long videojuegoId) {
        if (!repo.quitarDeseo(id, videojuegoId)) {
            throw new NoEncontradoException("El videojuego " + videojuegoId
                    + " no está en la lista de deseos del usuario " + id);
        }
        return ResponseEntity.noContent().build();
    }

    private Usuario existente(long id) {
        return repo.findById(id).orElseThrow(() -> NoEncontradoException.de("El usuario", id));
    }
}
