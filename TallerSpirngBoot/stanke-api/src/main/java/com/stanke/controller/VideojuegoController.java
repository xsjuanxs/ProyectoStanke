package com.stanke.controller;

import com.stanke.model.Videojuego;
import com.stanke.repository.VideojuegoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Endpoints REST de la tabla principal "videojuego":
 *   GET    /videojuegos              → lista todos    200
 *   GET    /videojuegos/{id}         → uno por id     200 · 404
 *   POST   /videojuegos     + JSON   → crea           201 · 409
 *   PUT    /videojuegos/{id} + JSON  → actualiza      200 · 404 · 409
 *   DELETE /videojuegos/{id}         → elimina        204 · 404 · 409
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
    public ResponseEntity<Videojuego> buscar(@PathVariable("id") long id) {
        return repo.findById(id)
                   .map(ResponseEntity::ok)
                   .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Videojuego> crear(@RequestBody Videojuego videojuego) {
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.save(videojuego));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> actualizar(@PathVariable("id") long id,
                                           @RequestBody Videojuego videojuego) {
        return repo.update(id, videojuego)
                ? ResponseEntity.ok().build()
                : ResponseEntity.notFound().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") long id) {
        return repo.delete(id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}
