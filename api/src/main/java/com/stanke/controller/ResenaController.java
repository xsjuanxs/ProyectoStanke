package com.stanke.controller;

import com.stanke.error.NoEncontradoException;
import com.stanke.model.Resena;
import com.stanke.repository.ResenaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 *   GET    /resenas[?videojuegoId=&usuarioId=]   lista        200
 *   GET    /resenas/{id}                         una          200 · 404
 *   POST   /resenas                              crea         201 · 409 (trigger RN-15, RN-08, RN-09)
 *   PUT    /resenas/{id}                         actualiza    200 · 404 · 409
 *   DELETE /resenas/{id}                         elimina      204 · 404
 */
@RestController
@RequestMapping("/resenas")
public class ResenaController {

    private final ResenaRepository repo;

    public ResenaController(ResenaRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Resena> listar(@RequestParam(name = "videojuegoId", required = false) Long videojuegoId,
                               @RequestParam(name = "usuarioId", required = false) Long usuarioId) {
        return repo.findAll(videojuegoId, usuarioId);
    }

    @GetMapping("/{id}")
    public Resena buscar(@PathVariable("id") long id) {
        return existente(id);
    }

    @PostMapping
    public ResponseEntity<Resena> crear(@RequestBody Resena r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.save(r));
    }

    @PutMapping("/{id}")
    public Resena actualizar(@PathVariable("id") long id, @RequestBody Resena r) {
        if (!repo.update(id, r)) {
            throw NoEncontradoException.de("La reseña", id);
        }
        return existente(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") long id) {
        if (!repo.delete(id)) {
            throw NoEncontradoException.de("La reseña", id);
        }
        return ResponseEntity.noContent().build();
    }

    private Resena existente(long id) {
        return repo.findById(id).orElseThrow(() -> NoEncontradoException.de("La reseña", id));
    }
}
