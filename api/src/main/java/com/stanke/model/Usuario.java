package com.stanke.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Fila de "usuario" tal como la devuelve la API.
 * No incluye contrasena_hash: nunca se envía al cliente.
 * El saldo solo cambia con recargas, compras y reembolsos (procedimientos).
 */
public record Usuario(
        Long id,
        String nombre,
        String correo,
        String rol,              // jugador | desarrollador | administrador   (RN-03)
        String estado,           // activo | suspendido
        OffsetDateTime fechaRegistro,
        BigDecimal saldo) { }
