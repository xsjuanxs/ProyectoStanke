package com.stanke.controller;

import com.stanke.error.NoEncontradoException;
import com.stanke.model.NuevoVideojuego;
import com.stanke.model.Videojuego;
import com.stanke.repository.VideojuegoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 *   GET    /videojuegos                        lista                               200
 *   GET    /videojuegos/{id}                   uno, con géneros e imágenes         200 · 404
 *   POST   /videojuegos                        CALL pr_publicar_videojuego (RF-03) 201 · 400 · 409
 *   PUT    /videojuegos/{id}                   actualiza (trigger RN-16 si cambia el precio)
 *                                                                                   200 · 404 · 409
 *   DELETE /videojuegos/{id}                   elimina                             204 · 404 · 409
 *   GET    /videojuegos/{id}/historial-precios auditoría del trigger RN-16         200 · 404
 */
@RestController
@RequestMapping("/videojuegos")
public class VideojuegoController {

    private final VideojuegoRepository repo;

    public VideojuegoController(VideojuegoRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Videojuego> listar() {
        return repo.findAll();
    }

    @GetMapping("/{id}")
    public Map<String, Object> buscar(@PathVariable("id") long id) {
        Videojuego v = existente(id);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", v.id());
        r.put("desarrolladorId", v.desarrolladorId());
        r.put("titulo", v.titulo());
        r.put("descripcion", v.descripcion());
        r.put("precio", v.precio());
        r.put("fechaLanzamiento", v.fechaLanzamiento());
        r.put("estado", v.estado());
        r.putAll(repo.extras(id));
        return r;
    }

    @PostMapping
    public ResponseEntity<Videojuego> publicar(@RequestBody NuevoVideojuego nuevo) {
        long id = repo.publicar(nuevo);
        return ResponseEntity.status(HttpStatus.CREATED).body(existente(id));
    }

    @PutMapping("/{id}")
    public Videojuego actualizar(@PathVariable("id") long id, @RequestBody Videojuego v) {
        if (!repo.update(id, v)) {
            throw NoEncontradoException.de("El videojuego", id);
        }
        return existente(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") long id) {
        if (!repo.delete(id)) {
            throw NoEncontradoException.de("El videojuego", id);
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/historial-precios")
    public List<Map<String, Object>> historialPrecios(@PathVariable("id") long id) {
        existente(id);
        return repo.historialPrecios(id);
    }

    private Videojuego existente(long id) {
        return repo.findById(id).orElseThrow(() -> NoEncontradoException.de("El videojuego", id));
    }
}
