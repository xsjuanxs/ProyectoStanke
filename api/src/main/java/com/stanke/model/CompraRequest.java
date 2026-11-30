package com.stanke.model;

import java.util.List;

/**
 * Cuerpo de POST /compras (caso de uso principal, RF-06):
 *   {"usuarioId": 9, "videojuegoIds": [1, 5, 9]}
 * El monto no se envía: lo calcula el procedimiento con el precio vigente.
 */
public record CompraRequest(Long usuarioId, List<Long> videojuegoIds) { }
