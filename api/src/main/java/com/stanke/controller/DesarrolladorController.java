package com.stanke.controller;

import com.stanke.error.NoEncontradoException;
import com.stanke.model.Desarrollador;
import com.stanke.repository.DesarrolladorRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 *   GET    /desarrolladores                       lista                 200
 *   GET    /desarrolladores/{id}                  uno                   200 · 404
 *   POST   /desarrolladores                       crea                  201 · 409
 *   PUT    /desarrolladores/{id}                  actualiza             200 · 404 · 409
 *   DELETE /desarrolladores/{id}                  elimina               204 · 404 · 409
 *   GET    /desarrolladores/{id}/reporte-ventas?desde=2026-01-01&hasta=2026-12-31
 *                                                 fn_reporte_ventas_desarrollador (RF-15)  200 · 400
 */
@RestController
@RequestMapping("/desarrolladores")
public class DesarrolladorController {

    private final DesarrolladorRepository repo;

    public DesarrolladorController(DesarrolladorRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Desarrollador> listar() {
        return repo.findAll();
    }

    @GetMapping("/{id}")
    public Desarrollador buscar(@PathVariable("id") long id) {
        return existente(id);
    }

    @PostMapping
    public ResponseEntity<Desarrollador> crear(@RequestBody Desarrollador d) {
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.save(d));
    }

    @PutMapping("/{id}")
    public Desarrollador actualizar(@PathVariable("id") long id, @RequestBody Desarrollador d) {
        if (!repo.update(id, d)) {
            throw NoEncontradoException.de("El desarrollador", id);
        }
        return existente(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") long id) {
        if (!repo.delete(id)) {
            throw NoEncontradoException.de("El desarrollador", id);
        }
        return ResponseEntity.noContent().build();
    }

    /** Sin fechas: año en curso. Las validaciones de la función (RAISE) responden 400. */
    @GetMapping("/{id}/reporte-ventas")
    public List<Map<String, Object>> reporteVentas(
            @PathVariable("id") long id,
            @RequestParam(name = "desde", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(name = "hasta", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        LocalDate hoy = LocalDate.now();
        return repo.reporteVentas(id,
                desde != null ? desde : hoy.withDayOfYear(1),
                hasta != null ? hasta : hoy);
    }

    private Desarrollador existente(long id) {
        return repo.findById(id).orElseThrow(() -> NoEncontradoException.de("El desarrollador", id));
    }
}
