package com.stanke.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Cuerpo de POST /videojuegos → CALL pr_publicar_videojuego (RF-03).
 * El juego se crea en estado 'pendiente' (RN-07) con sus géneros e imágenes
 * en una sola transacción.
 *
 *   {"desarrolladorId": 5, "titulo": "Selva Neón", "descripcion": "...",
 *    "precio": 19.99, "fechaLanzamiento": "2026-12-15",
 *    "generoIds": [1, 6], "imagenes": ["https://.../1.png"]}
 */
public record NuevoVideojuego(
        Long desarrolladorId,
        String titulo,
        String descripcion,
        BigDecimal precio,
        LocalDate fechaLanzamiento,
        List<Long> generoIds,
        List<String> imagenes) { }
