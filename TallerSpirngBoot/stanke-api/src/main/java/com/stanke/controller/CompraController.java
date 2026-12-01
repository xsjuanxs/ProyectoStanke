package com.stanke.controller;

import com.stanke.model.Compra;
import com.stanke.model.CompraRequest;
import com.stanke.repository.CompraRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 *   GET  /compras                → lista todas                          200
 *   GET  /compras/{id}           → una por id                           200 · 404
 *   POST /compras        + JSON  → INSERT directo                       201 · 409 (FK / CHECK)
 *   POST /compras/comprar + JSON → CALL pr_comprar_videojuego (reto)    201 · 400 (RAISE EXCEPTION)
 */
@RestController
@RequestMapping("/compras")
public class CompraController {

    private final CompraRepository repo;

    public CompraController(CompraRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Compra> listar() {
        return repo.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Compra> buscar(@PathVariable("id") long id) {
        return repo.findById(id)
                   .map(ResponseEntity::ok)
                   .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Compra> crear(@RequestBody Compra compra) {
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.save(compra));
    }

    @PostMapping("/comprar")
    public ResponseEntity<Compra> comprar(@RequestBody CompraRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.comprar(request));
    }
}
