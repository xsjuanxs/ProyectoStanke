package com.stanke.controller;

import com.stanke.error.NoEncontradoException;
import com.stanke.model.Promocion;
import com.stanke.repository.PromocionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 *   GET    /promociones        lista                              200
 *   GET    /promociones/{id}   una                                200 · 404
 *   POST   /promociones        CALL pr_crear_promocion (RF-14)    201 · 400
 *   PUT    /promociones/{id}   actualiza                          200 · 404 · 409
 *   DELETE /promociones/{id}   elimina                            204 · 404
 */
@RestController
@RequestMapping("/promociones")
public class PromocionController {

    private final PromocionRepository repo;

    public PromocionController(PromocionRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Promocion> listar() {
        return repo.findAll();
    }

    @GetMapping("/{id}")
    public Promocion buscar(@PathVariable("id") long id) {
        return existente(id);
    }

    @PostMapping
    public ResponseEntity<Promocion> crear(@RequestBody Promocion p) {
        long id = repo.crear(p);
        return ResponseEntity.status(HttpStatus.CREATED).body(existente(id));
    }

    @PutMapping("/{id}")
    public Promocion actualizar(@PathVariable("id") long id, @RequestBody Promocion p) {
        if (!repo.update(id, p)) {
            throw NoEncontradoException.de("La promoción", id);
        }
        return existente(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") long id) {
        if (!repo.delete(id)) {
            throw NoEncontradoException.de("La promoción", id);
        }
        return ResponseEntity.noContent().build();
    }

    private Promocion existente(long id) {
        return repo.findById(id).orElseThrow(() -> NoEncontradoException.de("La promoción", id));
    }
}
