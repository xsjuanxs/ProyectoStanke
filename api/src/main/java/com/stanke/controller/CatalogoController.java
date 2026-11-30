package com.stanke.controller;

import com.stanke.repository.CatalogoRepository;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Catálogo de la tienda (solo lectura): vistas y subconsultas.
 *
 *   GET /catalogo[?todos=true]                         vista v_catalogo               200
 *   GET /catalogo/buscar?texto=&generoId=&precioMax=   subconsulta EXISTS             200
 *                                                      (fn_buscar_videojuegos)
 *   GET /catalogo/top-vendidos[?limite=10]             vista v_top_vendidos           200
 */
@RestController
@RequestMapping("/catalogo")
public class CatalogoController {

    private final CatalogoRepository repo;

    public CatalogoController(CatalogoRepository repo) {
        this.repo = repo;
    }

    /** Por defecto solo los juegos publicados (los que se pueden comprar). */
    @GetMapping
    public List<Map<String, Object>> catalogo(
            @RequestParam(name = "todos", defaultValue = "false") boolean todos) {
        return repo.catalogo(todos);
    }

    /** Todos los filtros son opcionales; vacío = no filtrar. */
    @GetMapping("/buscar")
    public List<Map<String, Object>> buscar(
            @RequestParam(name = "texto", required = false) String texto,
            @RequestParam(name = "generoId", required = false) Long generoId,
            @RequestParam(name = "precioMax", required = false) BigDecimal precioMax) {
        return repo.buscar(texto, generoId, precioMax);
    }

    @GetMapping("/top-vendidos")
    public List<Map<String, Object>> topVendidos(
            @RequestParam(name = "limite", defaultValue = "10") int limite) {
        return repo.topVendidos(Math.max(1, Math.min(limite, 50)));
    }
}
