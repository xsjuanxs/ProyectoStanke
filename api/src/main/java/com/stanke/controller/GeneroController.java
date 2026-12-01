package com.stanke.controller;

import com.stanke.error.NoEncontradoException;
import com.stanke.model.Genero;
import com.stanke.repository.GeneroRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 *   GET    /generos         lista       200
 *   GET    /generos/{id}    uno         200 · 404
 *   POST   /generos         crea        201 · 409 (nombre repetido)
 *   PUT    /generos/{id}    actualiza   200 · 404 · 409
 *   DELETE /generos/{id}    elimina     204 · 404 · 409 (si algún juego lo usa)
 */
@RestController
@RequestMapping("/generos")
public class GeneroController {

    private final GeneroRepository repo;

    public GeneroController(GeneroRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Genero> listar() {
        return repo.findAll();
    }

    @GetMapping("/{id}")
    public Genero buscar(@PathVariable("id") long id) {
        return existente(id);
    }

    @PostMapping
    public ResponseEntity<Genero> crear(@RequestBody Genero g) {
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.save(g));
    }

    @PutMapping("/{id}")
    public Genero actualizar(@PathVariable("id") long id, @RequestBody Genero g) {
        if (!repo.update(id, g)) {
            throw NoEncontradoException.de("El género", id);
        }
        return existente(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") long id) {
        if (!repo.delete(id)) {
            throw NoEncontradoException.de("El género", id);
        }
        return ResponseEntity.noContent().build();
    }

    private Genero existente(long id) {
        return repo.findById(id).orElseThrow(() -> NoEncontradoException.de("El género", id));
    }
}
