package com.stanke.controller;

import com.stanke.error.NoEncontradoException;
import com.stanke.model.CompraRequest;
import com.stanke.repository.CompraRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Compras · caso de uso principal RF-06 (R8).
 *
 *   GET  /compras                      lista (vista v_compras_detalle)          200
 *   GET  /compras/{id}                 una                                      200 · 404
 *   POST /compras                      CALL pr_comprar_videojuegos: compra uno o
 *        {"usuarioId":9,               varios juegos en UNA transacción          201
 *         "videojuegoIds":[1,9]}       regla de negocio (RAISE EXCEPTION)        400
 *                                      restricción / trigger (23xxx)             409
 *   POST /compras/{id}/reembolso       CALL pr_reembolsar_compra (RF-17)         200 · 400
 *        {"usuarioId":9}
 */
@RestController
@RequestMapping("/compras")
public class CompraController {

    private final CompraRepository repo;

    public CompraController(CompraRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Map<String, Object>> listar() {
        return repo.findAll();
    }

    @GetMapping("/{id}")
    public Map<String, Object> buscar(@PathVariable("id") long id) {
        return existente(id);
    }

    /**
     * Respuesta 201:
     *   {"compras":[{...},{...}], "total": 46.24, "saldoRestante": 83.76}
     * Si falla, no queda nada a medias: la respuesta es 400/409 con el mensaje
     * del procedimiento o del trigger, y el saldo y la biblioteca no cambian.
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> comprar(@RequestBody CompraRequest request) {
        if (request.usuarioId() == null) {
            throw new IllegalArgumentException("Debe indicar el usuario que compra (usuarioId)");
        }
        List<Long> ids = repo.comprar(request);
        List<Map<String, Object>> compras = ids.stream().map(this::existente).toList();
        BigDecimal total = compras.stream()
                .map(c -> (BigDecimal) c.get("monto"))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("compras", compras);
        cuerpo.put("total", total);
        cuerpo.put("saldoRestante", repo.saldo(request.usuarioId()));
        return ResponseEntity.status(HttpStatus.CREATED).body(cuerpo);
    }

    @PostMapping("/{id}/reembolso")
    public Map<String, Object> reembolsar(@PathVariable("id") long id,
                                          @RequestBody Map<String, Long> cuerpo) {
        Long usuarioId = cuerpo.get("usuarioId");
        if (usuarioId == null) {
            throw new IllegalArgumentException("Debe indicar el usuario que pide el reembolso (usuarioId)");
        }
        repo.reembolsar(usuarioId, id);
        Map<String, Object> r = new LinkedHashMap<>(existente(id));
        r.put("saldoUsuario", repo.saldo(usuarioId));
        return r;
    }

    private Map<String, Object> existente(long id) {
        return repo.findById(id).orElseThrow(() -> NoEncontradoException.de("La compra", id));
    }
}
