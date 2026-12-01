package com.stanke.model;

/**
 * Cuerpo JSON de POST /compras/comprar:  {"usuarioId": 3, "videojuegoId": 2}
 * El monto no se envía: lo calcula el procedimiento con el precio del juego.
 */
public record CompraRequest(long usuarioId, long videojuegoId) { }
