package com.stanke.model;

import java.time.OffsetDateTime;

/**
 * Fila de "resena". Al crearla se dispara trg_rn15_resena_solo_propios
 * (BEFORE INSERT): si el juego no está en la biblioteca del autor → 409.
 * calificacion fuera de 1..5 (RN-08) o segunda reseña del mismo juego (RN-09) → 409.
 */
public record Resena(
        Long id,
        Long usuarioId,
        Long videojuegoId,
        Integer calificacion,
        String comentario,
        OffsetDateTime fecha) { }
